import {
  buildAggregator, createContext, reserve, sequentialSelector
} from './reservation-scenario.js';

export const options = {
  scenarios: {
    reservation: {
      executor: 'ramping-arrival-rate',

      startRate: 50,
      timeUnit: '1s',

      preAllocatedVUs: 300,
      maxVUs: 500,

      stages: [
        { duration: '1m', target: 50 },
        { duration: '10m', target: 6000 },
      ],
      gracefulStop: '30s'
    }
  },
  thresholds: {
    checks: ['rate==1'],
    dropped_iterations: ['count==0'],
    reservation_other_failures: ['count==0'],
  }
}

const { env, states } = createContext();
const acceptedStatuses = [201];
const selector = sequentialSelector(env, states['dataSource']);
const aggregator = buildAggregator(states, acceptedStatuses);

export default reserve(env, selector, aggregator, acceptedStatuses);
