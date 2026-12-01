import { z } from 'zod';

// 환경변수 런타임 검증. 누락되면 렌더 전에 바로 실패한다
const envSchema = z.object({
  MODE: z.string(),
  VITE_API_BASE_URL: z.string().min(1),
});

export const env = envSchema.parse(import.meta.env);
