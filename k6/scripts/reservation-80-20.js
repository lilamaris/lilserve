import {
  buildAggregator, createContext, options as buildOptions, reserve, concentratedSelector,
} from './reservation-scenario.js';

const { env, states } = createContext();
const acceptedStatuses = [201, 409];
const selector = concentratedSelector(env, states['dataSource']);
const aggregator = buildAggregator(states, acceptedStatuses);

export const options = buildOptions(env);
export default reserve(env, selector, aggregator, acceptedStatuses);
