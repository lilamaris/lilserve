import { check } from 'k6';
import { SharedArray } from 'k6/data';
import exec from 'k6/execution';
import http from 'k6/http';
import { Counter } from 'k6/metrics';

const DAY_MS = 24 * 60 * 60 * 1000;

export function createContext() {
  const baseUrl = readEnvOrDefault("BASE_URL", "http://localhost:8080").replace(/\/+$/, '');
  const rate = parseInteger(readEnvOrDefault('RATE', '50'));
  const duration = readEnvOrDefault('DURATION', '30s');
  const durationSeconds = parseDurationSeconds(duration);
  const preAllocatedVUs = parseInteger(readEnvOrDefault('PRE_ALLOCATED_VUS', '50'));
  const maxVUs = parseInteger(readEnvOrDefault('MAX_VUS', preAllocatedVUs));
  const startDate = new Date(`${readEnvOrDefault('START_DATE', '2026-01-01')}T00:00:00Z`);
  const dataPath = readEnvOrDefault('DATA_FILE', '../data/reservation-data.json');
  const dataSource = getDataSource(dataPath);
  if (dataSource.length === 0) {
    throw new Error('The reservation data contains no seat and schedule combinations.');
  }

  const weeks = Math.ceil((rate * durationSeconds + 1) / dataSource.length);
  const capacity = weeks * dataSource.length;
  const endDate = new Date(startDate.getTime() + (weeks * 7 - 1) * DAY_MS);

  const created = new Counter('reservations_created');
  const conflicts = new Counter('reservation_conflicts');
  const otherFailures = new Counter('reservation_other_failures');

  return {
    env: {
      baseUrl,
      rate,
      duration,
      preAllocatedVUs,
      maxVUs,
      startDate,
      endDate,
      dataPath,
      durationSeconds,
      capacity
    },
    states: {
      dataSource,
      created,
      conflicts,
      otherFailures
    }
  }
}

export function options(env, additionalThresholds = {}) {
  return {
    discardResponseBodies: true,
    scenarios: {
      reservations: {
        executor: 'constant-arrival-rate',
        rate: env['rate'],
        duration: env['duration'],
        preAllocatedVUs: env['preAllocatedVUs'],
        maxVUs: env['maxVUs'],
      },
    },
    thresholds: {
      ...additionalThresholds,
      ...getDefaultThresholds(),
    },
  }
}

function getDefaultThresholds() {
  return {
    checks: ['rate==1'],
    dropped_iterations: ['count==0'],
    reservation_other_failures: ['count==0'],
  }
}

export function concentratedSelector(env, datasource) {
  if (datasource.length < 2) {
    throw new Error('The 80-20 distribution requires at least two reservation combinations.');
  }

  const slots = prepareWeeklySlots(env['dataPath'], env['startDate'], datasource)
  const popularSlots = Math.max(1, Math.floor(slots.length / 5))

  return (idx) => {
    const slotIndex = idx % 5 < 4
      ? Math.floor(Math.random() * popularSlots)
      : popularSlots + Math.floor(Math.random() * (slots.length - popularSlots))
    const slot = slots[slotIndex]
    return requestBodyBuilder(slot, slot['reservationDate']);
  }
}

function prepareWeeklySlots(dataPath, startDate, datasource) {
  return new SharedArray(`dated reservation slots: ${dataPath} ${startDate.toISOString()}`, () =>
    datasource.map((slot) => ({
      ...slot,
      reservationDate: dateWithinWeek(startDate, slot['dayOfWeek'])
    })),
  );
}

function dateWithinWeek(weekStart, dayOfWeek) {
  const startDay = weekStart.getUTCDay() || 7;
  const dayOffset = (dayOfWeek - startDay + 7) % 7;
  return new Date(weekStart.getTime() + dayOffset * DAY_MS)
    .toISOString()
    .slice(0, 10)
}

function requestBodyBuilder({ roomId, seatId, scheduleId }, reservationDate) {
  return {
    roomId,
    seatId,
    scheduleIds: [scheduleId],
    reservationDate
  }
}

export function sequentialSelector(env, datasource) {
  return (idx) => {
    if (idx >= env['capacity']) {
      exec.test.abort('Unique reservation combinations exhausted.');
    }
    const slot = datasource[idx % datasource.length]
    const week = Math.floor(idx / datasource.length)
    const weekStart = new Date(env['startDate'].getTime() + week * 7 * DAY_MS)
    return requestBodyBuilder(slot, dateWithinWeek(weekStart, slot['dayOfWeek']));
  }
}

export function reserve(env, selector, aggregator, acceptedStatuses) {
  const expectedStatuses = http.expectedStatuses(...acceptedStatuses);
  return () => {
    const index = exec.scenario.iterationInTest;
    const requestBody = selector(index);
    const response = http.post(
      `${env['baseUrl']}/api/v1/reservations`,
      JSON.stringify(requestBody),
      {
        headers: { 'Content-Type': 'application/json' },
        responseCallback: expectedStatuses,
        redirects: 0,
        tags: { name: 'POST /api/v1/reservations' },
      },
    );
    aggregator(response);
  };
}

export function buildAggregator(states, acceptedStatuses) {
  return (response) => {
    const succeeded = response.status === 201;
    const conflicted = response.status === 409;

    states['created'].add(succeeded ? 1 : 0);
    states['conflicts'].add(conflicted ? 1 : 0);
    states['otherFailures'].add(!succeeded && !conflicted ? 1 : 0);

    check(response, {
      [`expected reservation status (${acceptedStatuses.join(' or ')})`]:
        (result) => acceptedStatuses.includes(result.status),
    });
  }
}

function getDataSource(dataPath) {
  return new SharedArray('weekly reservation combinations', () => {
    const rooms = JSON.parse(open(dataPath));

    // Visit different seats before moving to the next slot in each room.
    return rooms.flatMap(({ roomId, seatIds, schedules }) =>
      schedules.flatMap(({ scheduleId, dayOfWeek }) =>
        seatIds.map((seatId) => ({ roomId, seatId, scheduleId, dayOfWeek })),
      ),
    );
  });
}

function readEnvOrDefault(name, fallback) {
  return __ENV[name] ?? fallback;
}

function parseInteger(input) {
  return Number.parseInt(input, 10);
}

function parseDurationSeconds(duration) {
  const secondsPerUnit = { h: 3600, m: 60, s: 1, ms: 0.001 };
  let seconds = 0;
  for (const [, amount, unit] of duration.matchAll(/(\d+(?:\.\d+)?|\.\d+)(ms|h|m|s)/g)) {
    seconds += Number(amount) * secondsPerUnit[unit];
  }
  return seconds;
}
