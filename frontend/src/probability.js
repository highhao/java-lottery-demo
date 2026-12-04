import { message } from './locale.js';

/** 將畫面的百分比轉為 API 使用的萬分比，避免浮點數造成誤差。 */
export function toBasisPoints(value, minimum = 0) {
  const text = String(value).trim();
  if (!/^\d{1,3}(\.\d{1,2})?$/.test(text)) {
    throw new Error(message('機率請輸入 0 至 100，最多兩位小數。', 'Enter a probability from 0 to 100 with at most two decimal places.'));
  }
  const [whole, fraction = ''] = text.split('.');
  const result = Number(whole) * 100 + Number(fraction.padEnd(2, '0'));
  if (result < minimum || result > 10000) {
    throw new Error(minimum ? message('獎品機率須介於 0.01% 至 100%。', 'Prize probability must be between 0.01% and 100%.')
      : message('銘謝惠顧機率須介於 0% 至 100%。', 'No-prize probability must be between 0% and 100%.'));
  }
  return result;
}

export function toPercent(basisPoints) {
  return basisPoints / 100;
}
