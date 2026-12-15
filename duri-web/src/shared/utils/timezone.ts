/** 이 기기의 시간대 (예: Asia/Seoul) */
export const deviceTimezone = () => Intl.DateTimeFormat().resolvedOptions().timeZone;

const offsetOf = (timezone: string) => {
  const part = new Intl.DateTimeFormat('en-US', { timeZone: timezone, timeZoneName: 'shortOffset' })
    .formatToParts(new Date())
    .find((p) => p.type === 'timeZoneName');
  return part?.value ?? '';
};

/** 목록 라벨: "Asia/Seoul (GMT+9)" */
export const timezoneLabel = (timezone: string) => {
  const offset = offsetOf(timezone);
  return offset ? `${timezone} (${offset})` : timezone;
};

/** 고를 수 있는 시간대 목록. 지금 값과 기기 값은 목록에 없어도 넣는다 */
export const timezoneOptions = (...always: string[]) => {
  const zones = new Set(Intl.supportedValuesOf('timeZone'));
  always.forEach((zone) => zones.add(zone));
  return [...zones].sort();
};
