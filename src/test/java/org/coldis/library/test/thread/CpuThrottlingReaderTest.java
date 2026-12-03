package org.coldis.library.test.thread;

import java.nio.file.Files;
import java.nio.file.Path;

import org.coldis.library.thread.CpuThrottlingReader;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@link CpuThrottlingReader}: the throttling counters of fake cgroup trees
 * (v2 and both v1 controller folders) and the throttled share of a window.
 */
@DisplayName("CPU throttling reader")
public class CpuThrottlingReaderTest {

	/**
	 * Fake cgroup tree.
	 */
	@TempDir
	private Path cgroupRoot;

	/**
	 * Writes a statistics file.
	 *
	 * @param  directory        Directory (relative to the root).
	 * @param  periodsCounter   Name of the periods counter.
	 * @param  periods          Periods.
	 * @param  throttledPeriods Throttled periods.
	 * @throws Exception        If the file cannot be written.
	 */
	private void writeStatistics(
			final String directory,
			final String periodsCounter,
			final long periods,
			final long throttledPeriods) throws Exception {
		final Path folder = this.cgroupRoot.resolve(directory);
		Files.createDirectories(folder);
		Files.writeString(folder.resolve("cpu.stat"),
				"usage_usec 1000\n" + periodsCounter + " " + periods + "\nnr_throttled " + throttledPeriods + "\nthrottled_usec 10\n");
	}

	/**
	 * Tests cgroup v2 and v1 trees, and trees without counters.
	 *
	 * @throws Exception If the test fails.
	 */
	@Test
	@DisplayName("Reads cgroup v2, then v1 cpu and cpu,cpuacct; none without complete counters")
	public void testReadsCounters() throws Exception {
		this.writeStatistics("v2", "nr_periods", 1_000L, 0L);
		Assertions.assertEquals(new CpuThrottlingReader.Counters(1_000L, 0L), new CpuThrottlingReader(this.cgroupRoot.resolve("v2")).read());
		this.writeStatistics("v1-cpu/cpu", "nr_periods", 1_100L, 25L);
		Assertions.assertEquals(new CpuThrottlingReader.Counters(1_100L, 25L), new CpuThrottlingReader(this.cgroupRoot.resolve("v1-cpu")).read());
		this.writeStatistics("v1-cpuacct/cpu,cpuacct", "nr_periods", 1_200L, 30L);
		Assertions.assertEquals(new CpuThrottlingReader.Counters(1_200L, 30L), new CpuThrottlingReader(this.cgroupRoot.resolve("v1-cpuacct")).read());
		this.writeStatistics("partial", "other", 1_000L, 0L);
		Assertions.assertNull(new CpuThrottlingReader(this.cgroupRoot.resolve("partial")).read());
		Assertions.assertNull(new CpuThrottlingReader(this.cgroupRoot.resolve("missing")).read());
	}

	/**
	 * Tests the throttled share of a window.
	 */
	@Test
	@DisplayName("Throttled share: ratio of the increases, capped at 1, none without elapsed periods or with counters that went back")
	public void testThrottledRatio() {
		final CpuThrottlingReader.Counters first = new CpuThrottlingReader.Counters(1_000L, 0L);
		Assertions.assertEquals(0.25D, new CpuThrottlingReader.Counters(1_100L, 25L).getThrottledRatioSince(first), 0.0001D);
		Assertions.assertEquals(1D, new CpuThrottlingReader.Counters(1_010L, 50L).getThrottledRatioSince(first), 0.0001D);
		Assertions.assertNull(first.getThrottledRatioSince(first));
		Assertions.assertNull(new CpuThrottlingReader.Counters(10L, 0L).getThrottledRatioSince(first));
		Assertions.assertNull(new CpuThrottlingReader.Counters(1_100L, 0L).getThrottledRatioSince(new CpuThrottlingReader.Counters(1_000L, 5L)));
	}

}
