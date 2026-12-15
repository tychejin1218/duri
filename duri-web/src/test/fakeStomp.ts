import type { IFrame, IMessage, StompConfig } from '@stomp/stompjs';

type MessageCallback = (message: IMessage) => void;

/**
 * 테스트용 STOMP 클라이언트. setup.ts 가 '@stomp/stompjs' 를 이것으로 바꾼다.
 * 실제 연결은 하지 않고, 테스트가 연결·메시지·오류를 흉내 낸다.
 */
export class FakeStompClient {
  static instances: FakeStompClient[] = [];

  config: StompConfig;
  connectHeaders: Record<string, string> = {};
  active = false;
  subscriptions = new Map<string, MessageCallback>();

  constructor(config: StompConfig) {
    this.config = config;
    FakeStompClient.instances.push(this);
  }

  static latest(): FakeStompClient {
    const client = FakeStompClient.instances.at(-1);
    if (!client) throw new Error('STOMP 클라이언트가 만들어지지 않았다');
    return client;
  }

  activate() {
    this.active = true;
  }

  deactivate() {
    this.active = false;
    return Promise.resolve();
  }

  subscribe(destination: string, callback: MessageCallback) {
    this.subscriptions.set(destination, callback);
    return { id: destination, unsubscribe: () => this.subscriptions.delete(destination) };
  }

  /** beforeConnect 를 거쳐 연결된 것처럼 onConnect 를 부른다 */
  async connect() {
    this.subscriptions.clear();
    await this.config.beforeConnect?.(this as never);
    this.config.onConnect?.({} as IFrame);
  }

  /** 서버가 ERROR 프레임을 보낸 것처럼 */
  stompError() {
    this.config.onStompError?.({} as IFrame);
  }

  /** 구독한 목적지로 메시지가 온 것처럼 */
  emit(destination: string, body: unknown) {
    const callback = this.subscriptions.get(destination);
    if (!callback) throw new Error(`${destination} 를 구독하지 않았다`);
    callback({ body: JSON.stringify(body) } as IMessage);
  }
}
