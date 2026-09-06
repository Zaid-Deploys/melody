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
    const accessKey = env.AWS_ACCESS_KEY_ID?.trim()?.replace(/^["']|["']$/g, '');
    const secretKey = env.AWS_SECRET_ACCESS_KEY?.trim()?.replace(/^["']|["']$/g, '');
    const credentials = accessKey && secretKey
      ? { accessKeyId: accessKey, secretAccessKey: secretKey }
      : undefined;

    console.log(`[Storage] Initializing AwsStorageProvider for bucket: ${env.AWS_S3_BUCKET} in region: ${env.AWS_REGION} (custom credentials: ${!!credentials})`);

    this.client = new S3Client({ region: env.AWS_REGION, credentials });
    this.bucket = env.AWS_S3_BUCKET;
  }

  async upload(params: {
    key: string;
    data: Buffer | NodeJS.ReadableStream;
    contentType: string;
  }): Promise<UploadResult> {
    console.log(`[Storage] Uploading to S3: ${params.key} (${params.contentType})`);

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

    try {
      await this.client.send(
        new PutObjectCommand({
          Bucket: this.bucket,
          Key: params.key,
          Body: body,
          ContentType: params.contentType,
        }),
      );
      console.log(`[Storage] Successfully uploaded ${params.key} to S3`);
    } catch (err: any) {
      console.error(`[Storage] Failed to upload ${params.key} to S3:`, err?.message || err);
      if (err?.name === 'SignatureDoesNotMatch' || err?.Code === 'SignatureDoesNotMatch') {
        console.error('[Storage] CRITICAL: AWS S3 credentials invalid (SignatureDoesNotMatch). Please check AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY in .env');
      }
      throw err;
    }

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
