import { connectDatabase } from "./config/database.js";
import { env } from "./config/env.js";
import { createApp } from "./app.js";

async function startServer() {
  try {
    await connectDatabase();
    console.log(`[Rabitar] Connected to MongoDB at ${env.MONGODB_URI}`);

    const app = createApp();
    app.listen(env.PORT, () => {
      console.log(`[Rabitar] API server listening on http://127.0.0.1:${env.PORT} (${env.NODE_ENV})`);
    });
  } catch (err) {
    console.error("[Rabitar] Failed to start backend server:", err);
    process.exit(1);
  }
}

void startServer();
