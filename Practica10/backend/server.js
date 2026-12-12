import { createApp } from './app.js';

const port = process.env.PORT ?? 3000;
createApp().listen(port, '0.0.0.0', () => console.log(`ra10 backend on :${port}`));
