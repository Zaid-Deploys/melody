import type { StorageProvider } from './StorageProvider.js';
import { LocalStorageProvider } from './LocalStorageProvider.js';
import { AwsStorageProvider } from './AwsStorageProvider.js';
import { env } from '../config/env.js';

let cached: StorageProvider | null = null;

/**
 * The single place that decides AWS vs local. Every route/service calls
 * this instead of importing AwsStorageProvider or LocalStorageProvider
 * directly — this is what makes STORAGE_PROVIDER=aws → =local (the J7
 * migration, Section 30) a config change instead of a code change.
 *
 * Both classes are imported unconditionally (importing a module never
 * touches the network — only *instantiating* AwsStorageProvider does, and
 * that only happens when STORAGE_PROVIDER=aws), so this stays valid ESM
 * without needing a dynamic import.
 */
export function getStorageProvider(): StorageProvider {
  if (cached) return cached;
  console.log(`[Storage] Resolving provider. STORAGE_PROVIDER env: ${env.STORAGE_PROVIDER}`);
  cached = env.STORAGE_PROVIDER === 'aws' ? new AwsStorageProvider() : new LocalStorageProvider();
  return cached;
}
