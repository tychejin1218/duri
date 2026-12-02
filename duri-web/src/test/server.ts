import { setupServer } from 'msw/node';
import { defaultHandlers } from './handlers';

/** 테스트용 API 목업 서버. 기본 응답(defaultHandlers) 위에 테스트마다 server.use(...) 로 덮어쓴다 */
export const server = setupServer(...defaultHandlers);
