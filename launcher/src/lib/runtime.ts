const platformNames: Record<string, string> = {
  windows: 'Windows',
  darwin: 'macOS',
  macos: 'macOS',
  linux: 'Linux',
};

export function getPlatformLabel(platform: string | undefined): string {
  if (!platform) return 'Ambiente de desenvolvimento';
  return platformNames[platform] ?? platform;
}
