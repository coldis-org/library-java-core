package org.coldis.library.thread;

import java.nio.file.Path;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

/**
 * Reads the CPU throttling counters of the process's cgroup: the CPU quota
 * periods (the Linux scheduler's bandwidth control, CFS) that elapsed while the
 * cgroup had runnable tasks ({@code nr_periods}) and those in which it used its
 * whole quota and was throttled ({@code nr_throttled}), from {@code cpu.stat} in
 * the same cgroup directories {@link CpuLimits} reads the quota from (v2 at the
 * root, else v1 under {@code cpu} or {@code cpu,cpuacct}). The counters are
 * cumulative: the share of throttled periods of a window is the ratio of their
 * increases ({@link Counters#getThrottledRatioSince(Counters)}). Plain Java, no
 * framework; reads a file on every call, so callers keep it off hot paths.
 * Without a quota the counters do not grow, and there is no signal.
 */
public class CpuThrottlingReader {

	/**
	 * Periods counter.
	 */
	private static final String PERIODS_COUNTER = "nr_periods";

	/**
	 * Throttled periods counter.
	 */
	private static final String THROTTLED_PERIODS_COUNTER = "nr_throttled";

	/**
	 * Process-wide instance (the {@link CpuLimits#CGROUP_ROOT} root).
	 */
	private static final CpuThrottlingReader DEFAULT = new CpuThrottlingReader(CpuLimits.CGROUP_ROOT);

	/**
	 * Cumulative throttling counters.
	 *
	 * @param periods          CPU quota periods with runnable tasks.
	 * @param throttledPeriods Of those, periods in which the cgroup was throttled.
	 */
	public record Counters(long periods, long throttledPeriods) {

		/**
		 * Gets the share of throttled periods since earlier counters.
		 *
		 * @param  previous Earlier counters (null when there were none, such as after
		 *                      a failed read).
		 * @return          The share (0 to 1), or null when there are no earlier
		 *                  counters or no period elapsed (no quota, an idle cgroup,
		 *                  or counters that went back).
		 */
		public Double getThrottledRatioSince(
				final Counters previous) {
			final long elapsedPeriods = (previous == null ? 0L : this.periods - previous.periods());
			final long elapsedThrottledPeriods = (previous == null ? 0L : this.throttledPeriods - previous.throttledPeriods());
			return ((elapsedPeriods > 0) && (elapsedThrottledPeriods >= 0) ? Math.min(1D, elapsedThrottledPeriods / (double) elapsedPeriods) : null);
		}

	}

	/**
	 * Cgroup root.
	 */
	private final Path cgroupRoot;

	/**
	 * Constructor.
	 *
	 * @param cgroupRoot Cgroup root.
	 */
	public CpuThrottlingReader(final Path cgroupRoot) {
		this.cgroupRoot = Objects.requireNonNull(cgroupRoot);
	}

	/**
	 * Gets the process-wide instance.
	 *
	 * @return The process-wide instance.
	 */
	public static CpuThrottlingReader getDefault() {
		return CpuThrottlingReader.DEFAULT;
	}

	/**
	 * Parses the counters of a statistics file.
	 *
	 * @param  statistics Statistics file content (null when unreadable).
	 * @return            The counters, or null when the file lacks them.
	 */
	private static Counters parseCounters(
			final String statistics) {
		Long periods = null;
		Long throttledPeriods = null;
		for (final String line : StringUtils.defaultString(statistics).split("\\R")) {
			final String counter = StringUtils.substringBefore(line.trim(), " ");
			final String value = StringUtils.substringAfter(line.trim(), " ").trim();
			if (value.matches("\\d+")) {
				periods = (CpuThrottlingReader.PERIODS_COUNTER.equals(counter) ? Long.valueOf(value) : periods);
				throttledPeriods = (CpuThrottlingReader.THROTTLED_PERIODS_COUNTER.equals(counter) ? Long.valueOf(value) : throttledPeriods);
			}
		}
		return ((periods == null) || (throttledPeriods == null) ? null : new Counters(periods, throttledPeriods));
	}

	/**
	 * Reads the current counters, from the first cgroup directory that has them.
	 *
	 * @return The counters, or null when no cgroup statistics are available.
	 */
	public Counters read() {
		Counters counters = null;
		for (final Path directory : CpuLimits.getCgroupDirectories(this.cgroupRoot)) {
			counters = (counters == null ? CpuThrottlingReader.parseCounters(CpuLimits.readTrimmedCgroupFile(directory.resolve("cpu.stat"))) : counters);
		}
		return counters;
	}

}
