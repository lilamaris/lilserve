import { check } from 'k6';
import { SharedArray } from 'k6/data';
import exec from 'k6/execution';
import http from 'k6/http';
import { Counter } from 'k6/metrics';

const DAY_MS = 24 * 60 * 60 * 1000;
const baseUrl = (__ENV.BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const rate = positiveInteger('RATE', 50);
const durationSeconds = positiveInteger('DURATION_SECONDS', 30);
const preAllocatedVUs = positiveInteger('PRE_ALLOCATED_VUS', 50);
const maxVUs = positiveInteger('MAX_VUS', preAllocatedVUs);
const startDate = parseStartDate(__ENV.START_DATE);

if (maxVUs < preAllocatedVUs) {
    throw new Error('MAX_VUS must be at least PRE_ALLOCATED_VUS.');
}

const reservations = new SharedArray('weekly reservation combinations', () => {
    const rooms = JSON.parse(open(__ENV.DATA_FILE || '../data/reservation-data.json'));

    // Visit different seats before moving to the next slot in each room.
    return rooms.flatMap(({ roomId, seatIds, schedules }) =>
        schedules.flatMap(({ scheduleId, dayOfWeek }) =>
            seatIds.map((seatId) => ({ roomId, seatId, scheduleId, dayOfWeek })),
        ),
    );
});

if (reservations.length === 0) {
    throw new Error('The reservation data contains no seat and schedule combinations.');
}

const targetRequests = rate * durationSeconds;
const weeksLimit = Math.ceil(targetRequests / reservations.length);
const capacity = reservations.length * weeksLimit;

const created = new Counter('reservations_created');
const conflicts = new Counter('reservation_conflicts');
const otherFailures = new Counter('reservation_other_failures');

http.setResponseCallback(http.expectedStatuses(201));

export const options = {
    discardResponseBodies: true,
    scenarios: {
        reservations: {
            executor: 'constant-arrival-rate',
            rate,
            timeUnit: '1s',
            duration: `${durationSeconds}s`,
            preAllocatedVUs,
            maxVUs,
        },
    },
    thresholds: {
        checks: ['rate==1'],
        dropped_iterations: ['count==0'],
        reservation_conflicts: ['count==0'],
        reservation_other_failures: ['count==0'],
    },
};

export function setup() {
    const endDate = new Date(startDate.getTime() + (weeksLimit * 7 - 1) * DAY_MS);
    console.log(
        `Reservation date range (inclusive): ${startDate.toISOString().slice(0, 10)} to ` +
        endDate.toISOString().slice(0, 10),
    );
}

export default function () {
    // This index is unique across VUs in the scenario, even when requests finish out of order.
    const index = exec.scenario.iterationInTest;
    if (index >= capacity) {
        exec.test.abort('Unique reservation combinations exhausted.');
        return;
    }

    const week = Math.floor(index / reservations.length);
    const { roomId, seatId, scheduleId, dayOfWeek } = reservations[index % reservations.length];
    const startDay = startDate.getUTCDay() || 7;
    const dayOffset = (dayOfWeek - startDay + 7) % 7 + week * 7;
    const reservationDate = new Date(startDate.getTime() + dayOffset * DAY_MS)
        .toISOString()
        .slice(0, 10);

    const response = http.post(
        `${baseUrl}/api/v1/reservations`,
        JSON.stringify({ roomId, seatId, scheduleIds: [scheduleId], reservationDate }),
        {
            headers: { 'Content-Type': 'application/json' },
            redirects: 0,
            tags: { name: 'POST /api/v1/reservations' },
        },
    );

    const succeeded = check(response, { 'reservation created (201)': (result) => result.status === 201 });
    created.add(succeeded ? 1 : 0);
    conflicts.add(response.status === 409 ? 1 : 0);
    otherFailures.add(!succeeded && response.status !== 409 ? 1 : 0);
}

function positiveInteger(name, fallback) {
    const value = Number(__ENV[name] ?? fallback);
    if (!Number.isSafeInteger(value) || value < 1) {
        throw new Error(`${name} must be a positive integer.`);
    }
    return value;
}

function parseStartDate(value) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value || '')) {
        throw new Error('Set START_DATE to the first unused reservation date (YYYY-MM-DD).');
    }

    const date = new Date(`${value}T00:00:00Z`);
    if (Number.isNaN(date.getTime()) || date.toISOString().slice(0, 10) !== value) {
        throw new Error('START_DATE must be a valid calendar date.');
    }
    return date;
}
