package com.tenebrislabs.hytale.anticheat.util;

import com.hypixel.hytale.server.core.HytaleServer;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Wrapper for scheduling repeating tasks using the Hytale server scheduler.
 */
public class TaskScheduler {
  private static final ScheduledExecutorService EXECUTOR = HytaleServer.SCHEDULED_EXECUTOR;

  /**
   * Schedule a repeating task.
   *
   * @param task The task to run
   * @param initialDelaySeconds Initial delay before first execution
   * @param periodSeconds Period between executions
   * @return ScheduledFuture that can be cancelled
   */
  public static ScheduledFuture<?> scheduleRepeating(Runnable task, long initialDelaySeconds, long periodSeconds) {
    return EXECUTOR.scheduleAtFixedRate(task, initialDelaySeconds, periodSeconds, TimeUnit.SECONDS);
  }

  /**
   * Schedule a one-time delayed task.
   *
   * @param task The task to run
   * @param delaySeconds Delay before execution
   * @return ScheduledFuture that can be cancelled
   */
  public static ScheduledFuture<?> scheduleDelayed(Runnable task, long delaySeconds) {
    return EXECUTOR.schedule(task, delaySeconds, TimeUnit.SECONDS);
  }

  /**
   * Schedule a repeating task in milliseconds.
   *
   * @param task The task to run
   * @param initialDelayMs Initial delay before first execution in milliseconds
   * @param periodMs Period between executions in milliseconds
   * @return ScheduledFuture that can be cancelled
   */
  public static ScheduledFuture<?> scheduleRepeatingMillis(Runnable task, long initialDelayMs, long periodMs) {
    return EXECUTOR.scheduleAtFixedRate(task, initialDelayMs, periodMs, TimeUnit.MILLISECONDS);
  }
}
