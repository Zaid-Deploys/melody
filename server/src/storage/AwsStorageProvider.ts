import { DeleteObjectCommand, PutObjectCommand, S3Client } from '@aws-sdk/client-s3';
import { getSignedUrl } from '@aws-sdk/s3-request-presigner';
import { GetObjectCommand } from '@aws-sdk/client-s3';
import type { StorageProvider, UploadResult } from './StorageProvider.js';
import { env } from '../config/env.js';

/**
 * S3-backed StorageProvider — the Phase 1 AWS target. Credentials come from
 * the standard AWS credential chain (env vars / instance role), never
 * hardcoded here or shipped to the Android client (Section 31).
 *
 * NOTE: unlike LocalStorageProvider, this class cannot be exercised by the
 * test suite without real AWS credentials and a real bucket — it's written
 * against the documented S3 SDK contract and typechecks cleanly, but has
 * not been run against a live bucket. Flagging that honestly rather than
 * claiming a verification that didn't happen.
 */
export class AwsStorageProvider implements StorageProvider {
  private readonly client: S3Client;
  private readonly bucket: string;

  constructor() {
    if (!env.AWS_REGION || !env.AWS_S3_BUCKET) {
      throw new Error('AWS_REGION and AWS_S3_BUCKET must be set when STORAGE_PROVIDER=aws');
    }
    const credentials = env.AWS_ACCESS_KEY_ID && env.AWS_SECRET_ACCESS_KEY
      ? { accessKeyId: env.AWS_ACCESS_KEY_ID, secretAccessKey: env.AWS_SECRET_ACCESS_KEY }
      : undefined;
    this.client = new S3Client({ region: env.AWS_REGION, credentials });
    this.bucket = env.AWS_S3_BUCKET;
  }

  async upload(params: {
    key: string;
    data: Buffer | NodeJS.ReadableStream;
    contentType: string;
  }): Promise<UploadResult> {
    let body: Buffer;
    if (Buffer.isBuffer(params.data)) {
      body = params.data;
    } else {
      const chunks: Buffer[] = [];
      for await (const chunk of params.data) {
        chunks.push(Buffer.isBuffer(chunk) ? chunk : Buffer.from(chunk));
      }
      body = Buffer.concat(chunks);
    }

    await this.client.send(
      new PutObjectCommand({
        Bucket: this.bucket,
        Key: params.key,
        Body: body,
        ContentType: params.contentType,
      }),
    );

    return { key: params.key, sizeBytes: body.byteLength };
  }

  async getStreamUrl(key: string, expiresInSeconds = 3600): Promise<string> {
    const command = new GetObjectCommand({ Bucket: this.bucket, Key: key });
    return getSignedUrl(this.client, command, { expiresIn: expiresInSeconds });
  }

  async delete(key: string): Promise<void> {
    await this.client.send(new DeleteObjectCommand({ Bucket: this.bucket, Key: key }));
  }
}
