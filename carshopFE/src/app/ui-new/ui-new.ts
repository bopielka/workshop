export const isUiNew = (url: string): boolean => /^\/ui-new([/?#]|$)/.test(url);

/** What to put before a path to stay in the look of `url`. */
export const uiPrefix = (url: string): string => (isUiNew(url) ? '/ui-new' : '');
