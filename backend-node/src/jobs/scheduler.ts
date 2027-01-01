import cron, { type ScheduledTask } from "node-cron";
import {
  ingestArbeitnowFeed,
  ingestAtsBoards,
  ingestBucketedAggregators,
  ingestRemotiveFeed,
  markStaleJobsInactive
} from "../services/ingestion/ingestionService.js";

const scheduledTasks: ScheduledTask[] = [];

export function startScheduler(): void {
  if (scheduledTasks.length > 0) return;

  // Staggered ATS board batch poll every 45 minutes (20 oldest-polled boards per cycle across 110+ boards)
  const atsTask = cron.schedule("*/45 * * * *", async () => {
    try {
      const stats = await ingestAtsBoards({ limitBoards: 20, maxJobsPerBoard: 30 });
      console.log(
        `[Cron:ATS] polled=${stats.boardsPolled} fetched=${stats.fetchedCount} inserted=${stats.insertedCount} merged=${stats.mergedCount}`
      );
    } catch (err) {
      console.error("[Cron:ATS] failed:", err);
    }
  });

  // Remotive + Arbeitnow public feeds every 4 hours
  const publicFeedsTask = cron.schedule("0 */4 * * *", async () => {
    try {
      const [remotive, arbeitnow] = await Promise.all([
        ingestRemotiveFeed(60),
        ingestArbeitnowFeed(60)
      ]);
      console.log(
        `[Cron:PublicFeeds] remotive=${remotive.insertedCount} arbeitnow=${arbeitnow.insertedCount}`
      );
    } catch (err) {
      console.error("[Cron:PublicFeeds] failed:", err);
    }
  });

  // Bucketed Adzuna / JSearch India fresher & internship polling every 6 hours (quota-safe)
  const aggregatorTask = cron.schedule("30 */6 * * *", async () => {
    try {
      const stats = await ingestBucketedAggregators({
        provider: "both",
        bucketsPerRun: 2,
        maxJobsPerBucket: 20
      });
      if (stats.boardsPolled > 0) {
        console.log(
          `[Cron:Aggregators] buckets=${stats.boardsPolled} fetched=${stats.fetchedCount} inserted=${stats.insertedCount}`
        );
      }
    } catch (err) {
      console.error("[Cron:Aggregators] failed:", err);
    }
  });

  // Daily stale job cleanup at 03:15 UTC
  const cleanupTask = cron.schedule(
    "15 3 * * *",
    async () => {
      try {
        const deactivated = await markStaleJobsInactive(30);
        console.log(`[Cron:Cleanup] deactivated=${deactivated} stale jobs (>30d)`);
      } catch (err) {
        console.error("[Cron:Cleanup] failed:", err);
      }
    },
    { timezone: "UTC" }
  );

  scheduledTasks.push(atsTask, publicFeedsTask, aggregatorTask, cleanupTask);
  console.log(
    "[Rabitar] Scheduled cron workers active (ATS 45m, Remotive+Arbeitnow 4h, Aggregators 6h, Cleanup 03:15 UTC)"
  );
}

export function stopScheduler(): void {
  for (const task of scheduledTasks) {
    task.stop();
  }
  scheduledTasks.length = 0;
}
