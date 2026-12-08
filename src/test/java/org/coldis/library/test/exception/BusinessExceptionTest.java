package org.coldis.library.test.exception;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.coldis.library.exception.BusinessException;
import org.coldis.library.model.SimpleMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

/**
 * {@link BusinessException} default retry in: none for the status codes that are
 * not worth retrying, 30 seconds otherwise.
 */
@Isolated
@DisplayName("Business exception default retry in")
public class BusinessExceptionTest {

	/**
	 * Test message.
	 */
	private static final SimpleMessage MESSAGE = new SimpleMessage("test.error", "Test error.");

	/**
	 * Puts the default status codes back.
	 */
	@AfterEach
	public void restoreNoRetryStatusCodes() {
		BusinessException.setNoRetryStatusCodes(null);
	}

	/**
	 * Tests the default status codes that get no default retry in.
	 */
	@Test
	@DisplayName("By default, 400 and 404 (and a missing status, the default 400) get no retry in; other statuses get 30 seconds")
	public void testDefaultNoRetryStatusCodes() {
		Assertions.assertEquals(Set.of(400, 404), BusinessException.getNoRetryStatusCodes());
		Assertions.assertNull(BusinessException.getDefaultRetryIn(400));
		Assertions.assertNull(BusinessException.getDefaultRetryIn(404));
		Assertions.assertNull(BusinessException.getDefaultRetryIn(null));
		Assertions.assertEquals(Duration.ofSeconds(30), BusinessException.getDefaultRetryIn(409));
		Assertions.assertEquals(Duration.ofSeconds(30), BusinessException.getDefaultRetryIn(429));
		Assertions.assertNull(new BusinessException(BusinessExceptionTest.MESSAGE).getRetryIn());
		Assertions.assertNull(new BusinessException(BusinessExceptionTest.MESSAGE, 400).getRetryIn());
		Assertions.assertNull(new BusinessException(BusinessExceptionTest.MESSAGE, 404).getRetryIn());
		Assertions.assertNull(new BusinessException(List.of(BusinessExceptionTest.MESSAGE), (Integer) null).getRetryIn());
		Assertions.assertEquals(BusinessException.DEFAULT_RETRY_IN, new BusinessException(BusinessExceptionTest.MESSAGE, 409).getRetryIn());
		// An explicit retry in is kept, whatever the status.
		Assertions.assertEquals(Duration.ofSeconds(5),
				new BusinessException(List.of(BusinessExceptionTest.MESSAGE), 404, Duration.ofSeconds(5), null).getRetryIn());
		Assertions.assertNull(new BusinessException(List.of(BusinessExceptionTest.MESSAGE), 409, null, null).getRetryIn());
	}

	/**
	 * Tests a custom set of status codes that get no default retry in.
	 */
	@Test
	@DisplayName("A custom set replaces the default one whole; an empty set gives every status the default retry in; null restores the default")
	public void testCustomNoRetryStatusCodes() {
		BusinessException.setNoRetryStatusCodes(List.of(409, 422));
		Assertions.assertEquals(Set.of(409, 422), BusinessException.getNoRetryStatusCodes());
		Assertions.assertThrows(UnsupportedOperationException.class, () -> BusinessException.getNoRetryStatusCodes().add(400));
		Assertions.assertNull(new BusinessException(BusinessExceptionTest.MESSAGE, 409).getRetryIn());
		Assertions.assertNull(new BusinessException(BusinessExceptionTest.MESSAGE, 422).getRetryIn());
		Assertions.assertEquals(BusinessException.DEFAULT_RETRY_IN, new BusinessException(BusinessExceptionTest.MESSAGE, 404).getRetryIn());
		Assertions.assertEquals(BusinessException.DEFAULT_RETRY_IN, new BusinessException(BusinessExceptionTest.MESSAGE).getRetryIn());
		BusinessException.setNoRetryStatusCodes(Set.of());
		Assertions.assertEquals(BusinessException.DEFAULT_RETRY_IN, BusinessException.getDefaultRetryIn(400));
		BusinessException.setNoRetryStatusCodes(null);
		Assertions.assertEquals(Set.of(400, 404), BusinessException.getNoRetryStatusCodes());
		Assertions.assertNull(BusinessException.getDefaultRetryIn(404));
	}

}
