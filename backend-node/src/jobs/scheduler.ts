import cron, { type ScheduledTask } from "node-cron";
import {
  ingestAtsBoards,
  ingestRemotiveFeed,
  markStaleJobsInactive
} from "../services/ingestion/ingestionService.js";

const scheduledTasks: ScheduledTask[] = [];

export function startScheduler(): void {
  if (scheduledTasks.length > 0) return;

  // Staggered ATS board batch poll every 45 minutes (10 oldest-polled boards per cycle)
  const atsTask = cron.schedule("*/45 * * * *", async () => {
    try {
      const stats = await ingestAtsBoards({ limitBoards: 10, maxJobsPerBoard: 30 });
      console.log(
        `[Cron:ATS] polled=${stats.boardsPolled} fetched=${stats.fetchedCount} inserted=${stats.insertedCount} merged=${stats.mergedCount}`
      );
    } catch (err) {
      console.error("[Cron:ATS] failed:", err);
    }
  });

  // Remotive public remote-jobs feed every 4 hours
  const remotiveTask = cron.schedule("0 */4 * * *", async () => {
    try {
      const stats = await ingestRemotiveFeed(50);
      console.log(
        `[Cron:Remotive] fetched=${stats.fetchedCount} inserted=${stats.insertedCount} merged=${stats.mergedCount}`
      );
    } catch (err) {
      console.error("[Cron:Remotive] failed:", err);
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

  scheduledTasks.push(atsTask, remotiveTask, cleanupTask);
  console.log("[Rabitar] Scheduled cron workers active (ATS 45m, Remotive 4h, Cleanup 03:15 UTC)");
}

export function stopScheduler(): void {
  for (const task of scheduledTasks) {
    task.stop();
  }
  scheduledTasks.length = 0;
}
