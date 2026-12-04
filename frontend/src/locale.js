/** 依瀏覽器語言選擇錯誤提示；不支援時使用繁體中文。 */
export function message(zh, en) {
  const languages = navigator.languages?.length ? navigator.languages : [navigator.language];
  const selected = languages.find(language => /^(zh|en)(-|$)/i.test(language));
  return selected?.toLowerCase().startsWith('en') ? en : zh;
}
