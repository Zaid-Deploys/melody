import { Router } from 'express';
import { authRouter } from './auth/router.js';
import { usersRouter } from './users/router.js';
import { songsRouter } from './songs/router.js';
import { artistsRouter } from './artists/router.js';
import { albumsRouter } from './albums/router.js';
import { adminRouter } from './admin/router.js';
import { likesRouter } from './likes/router.js';
import { historyRouter } from './history/router.js';
import { playlistsRouter } from './playlists/router.js';
import { searchRouter } from './search/router.js';
import { recommendationsRouter } from './recommendations/router.js';

/**
 * Every versioned route mounts here, not directly on the app. app.ts only
 * ever needs to know about `/api/v1` as a whole.
 */
export const v1Router = Router();

v1Router.use('/auth', authRouter);
v1Router.use('/users', usersRouter);
v1Router.use('/songs', songsRouter);
v1Router.use('/artists', artistsRouter);
v1Router.use('/albums', albumsRouter);
v1Router.use('/admin', adminRouter);
v1Router.use('/likes', likesRouter);
v1Router.use('/history', historyRouter);
v1Router.use('/playlists', playlistsRouter);
v1Router.use('/search', searchRouter);
v1Router.use('/recommendations', recommendationsRouter);


