/**
 * Minimal structured logger. Deliberately small for Phase 1 — swap the
 * implementation later (e.g. pino) without touching call sites, since
 * everything imports `logger` from here rather than calling console.* directly.
 */
type LogFields = Record<string, unknown>;

function format(level: string, message: string, fields?: LogFields): string {
  const base = { level, message, time: new Date().toISOString(), ...fields };
  return JSON.stringify(base);
}

export const logger = {
  info(message: string, fields?: LogFields) {
    console.log(format('info', message, fields));
  },
  warn(message: string, fields?: LogFields) {
    console.warn(format('warn', message, fields));
  },
  error(message: string, fields?: LogFields) {
    console.error(format('error', message, fields));
  },
};
