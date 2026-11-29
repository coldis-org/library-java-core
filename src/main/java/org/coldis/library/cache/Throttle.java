package org.coldis.library.cache;

import java.time.Duration;

/**
 * Throttle: lets a key run at most once per interval. Implemented locally
 * ({@link LocalThrottle}) and, in the service library, across the instances
 * that share a database (a named view of its synchronized throttle). Callers
 * that may use either depend on this interface.
 */
public interface Throttle {

	/**
	 * A run acquired from the throttle, which {@link #release()} gives back when
	 * the run did not happen.
	 */
	interface Reservation {

		/**
		 * Gives the run back, so the key may run again within the interval. Releases
		 * only this reservation's own run, at most once: it does nothing when the key
		 * was acquired again since, or was already released, so calling it more than
		 * once is harmless. Only release a run whose action certainly did not happen.
		 */
		void release();

	}

	/**
	 * Acquires a run of the key, unless the key ran within the interval (as far as
	 * this throttle knows). Atomic per key: concurrent callers of the same key
	 * never both acquire it.
	 *
	 * @param  key      Key.
	 * @param  interval Interval between runs of the key.
	 * @return          The run acquired, or null when the key must wait.
	 */
	Reservation tryAcquire(
			String key,
			Duration interval);

}
