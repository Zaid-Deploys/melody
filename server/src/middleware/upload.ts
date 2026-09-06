import multer from 'multer';

/**
 * Admin song upload accepts three optional/required file fields in one
 * multipart request (Section 35 of the spec): audio (required), artwork,
 * lyrics. Files are held in memory only long enough to hand off to
 * StorageProvider.upload() — never written to a temp path on disk first.
 */
export const songUpload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 100 * 1024 * 1024 }, // 100MB ceiling per file
  fileFilter: (req, file, cb) => {
    if (file.fieldname === 'audio' && !file.mimetype.startsWith('audio/')) {
      cb(new Error('audio field must be an audio file'));
      return;
    }
    if (file.fieldname === 'artwork' && !file.mimetype.startsWith('image/')) {
      cb(new Error('artwork field must be an image file'));
      return;
    }
    cb(null, true);
  },
}).fields([
  { name: 'audio', maxCount: 1 },
  { name: 'artwork', maxCount: 1 },
  { name: 'lyrics', maxCount: 1 },
]);

export const imageUpload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 10 * 1024 * 1024 }, // 10MB ceiling
  fileFilter: (_req, file, cb) => {
    if (!file.mimetype.startsWith('image/')) {
      cb(new Error('Uploaded file must be an image'));
      return;
    }
    cb(null, true);
  },
}).single('image');

