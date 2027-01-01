import { connectDatabase } from "./config/database.js";
import { env } from "./config/env.js";
import { createApp } from "./app.js";
import { startScheduler } from "./jobs/scheduler.js";
import { upsertCuratedAtsSources } from "./seeds/atsSources.js";

async function startServer() {
  try {
    await connectDatabase();
    console.log(`[Rabitar] Connected to MongoDB at ${env.MONGODB_URI}`);

    const seededCount = await upsertCuratedAtsSources();
    if (seededCount > 0) {
      console.log(`[Rabitar] Seeded ${seededCount} curated ATS employer boards into ats_sources`);
    }

    const app = createApp();
    app.listen(env.PORT, () => {
      console.log(`[Rabitar] API server listening on http://127.0.0.1:${env.PORT} (${env.NODE_ENV})`);
      startScheduler();
    });
  } catch (err) {
    console.error("[Rabitar] Failed to start backend server:", err);
    process.exit(1);
  }
}

void startServer();
