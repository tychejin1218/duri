import { Outlet } from 'react-router-dom';
import { useRealtime } from './useRealtime';

/** 로그인한 화면들을 감싸 실시간 연결을 하나만 유지한다 (커플 연결 화면 포함) */
const RealtimeOutlet = () => {
  useRealtime();
  return <Outlet />;
};

export default RealtimeOutlet;
