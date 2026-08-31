// Runs before any test file is loaded. Provides just enough env config for
// src/config/env.ts to validate successfully — tests never need a real
// database or secret, just well-formed values.
process.env.DATABASE_URL ??= 'postgres://aura:aura@localhost:5432/aura';
process.env.JWT_ACCESS_SECRET ??= 'test-secret-at-least-16-chars';
process.env.STORAGE_PROVIDER ??= 'local';
