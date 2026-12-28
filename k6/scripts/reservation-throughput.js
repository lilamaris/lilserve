import {
  buildAggregator, createContext, options as buildOptions, reserve, sequentialSelector,
} from './reservation-scenario.js';

const { env, states } = createContext();
const acceptedStatuses = [201];
const selector = sequentialSelector(env, states['dataSource']);
const aggregator = buildAggregator(states, acceptedStatuses);

export const options = buildOptions(env, { reservation_conflicts: ['count==0'] });
export default reserve(env, selector, aggregator, acceptedStatuses);
