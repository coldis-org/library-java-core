package org.coldis.library.test.helper;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.List;

import org.coldis.library.helper.IpAddressHelper;
import org.coldis.library.helper.IpAddressRange;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * IP address ranges and literals on their own.
 */
@DisplayName("IP address range")
public class IpAddressRangeTest {

	/**
	 * Parses an address literal that must be valid.
	 *
	 * @param  addressLiteral Address literal.
	 * @return                The address.
	 */
	private static InetAddress parseValidAddress(
			final String addressLiteral) {
		final InetAddress address = IpAddressHelper.parseIpAddressLiteral(addressLiteral);
		Assertions.assertNotNull(address, addressLiteral);
		return address;
	}

	/**
	 * If a range contains an address literal.
	 *
	 * @param  addressRange   Address range.
	 * @param  addressLiteral Address literal.
	 * @return                If the range contains the address.
	 */
	private static boolean isInRange(
			final String addressRange,
			final String addressLiteral) {
		return IpAddressRange.parse(addressRange).contains(IpAddressRangeTest.parseValidAddress(addressLiteral));
	}

	/**
	 * CIDR edges: {@code /0} contains every address of its family, {@code /32}
	 * and {@code /128} (and single addresses) only their address, and the bit at
	 * the prefix boundary decides.
	 */
	@Test
	@DisplayName("CIDR edges: /0, /32, /128 and the prefix boundary")
	public void testCidrEdges() {
		Assertions.assertTrue(IpAddressRangeTest.isInRange("0.0.0.0/0", "0.0.0.0"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("0.0.0.0/0", "255.255.255.255"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("::/0", "::"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("::/0", "ffff:ffff:ffff:ffff:ffff:ffff:ffff:ffff"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("192.0.2.1/32", "192.0.2.1"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("192.0.2.1/32", "192.0.2.0"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("192.0.2.1/32", "192.0.2.2"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("192.0.2.1", "192.0.2.1"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("192.0.2.1", "192.0.2.3"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("2001:db8::1/128", "2001:db8::1"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("2001:db8::1/128", "2001:db8::0"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("2001:db8::1/128", "2001:db8::2"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("::1", "::1"));
		// Boundaries that do not fall on a byte.
		Assertions.assertTrue(IpAddressRangeTest.isInRange("172.16.0.0/12", "172.16.0.0"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("172.16.0.0/12", "172.31.255.255"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("172.16.0.0/12", "172.15.255.255"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("172.16.0.0/12", "172.32.0.0"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("fc00::/7", "fdff:ffff::1"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("fc00::/7", "fe00::1"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("10.0.0.0/8", "10.255.255.255"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("10.0.0.0/8", "11.0.0.0"));
		// Host bits after the prefix are cleared.
		Assertions.assertTrue(IpAddressRangeTest.isInRange("10.1.2.3/8", "10.200.0.1"));
		Assertions.assertFalse(IpAddressRange.parse("10.0.0.0/8").contains(null));
		Assertions.assertEquals("10.0.0.0/8", IpAddressRange.parse(" 10.0.0.0/8 ").toString());
	}

	/**
	 * An address of the other family is never in the range; an IPv4-mapped IPv6
	 * address is checked as IPv4, and an IPv4-mapped IPv6 range is its IPv4
	 * range.
	 */
	@Test
	@DisplayName("family mismatch and IPv4-mapped addresses")
	public void testFamilyMismatchAndIpv4MappedAddresses() throws Exception {
		Assertions.assertFalse(IpAddressRangeTest.isInRange("0.0.0.0/0", "::1"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("::/0", "192.0.2.1"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("::/0", "::ffff:192.0.2.1"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("192.0.2.0/24", "::ffff:192.0.2.9"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("::ffff:192.0.2.0/120", "192.0.2.9"));
		Assertions.assertFalse(IpAddressRangeTest.isInRange("::ffff:192.0.2.0/120", "192.0.3.9"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("::ffff:0.0.0.0/96", "203.0.113.1"));
		Assertions.assertTrue(IpAddressRangeTest.isInRange("::ffff:192.0.2.1", "192.0.2.1"));
		// An IPv4-mapped address built as IPv6 (not converted by the runtime) is
		// checked as IPv4.
		final byte[] mappedAddressBytes = new byte[] { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, (byte) 0xFF, (byte) 0xFF, (byte) 192, 0, 2, 9 };
		final Inet6Address mappedAddress = Inet6Address.getByAddress(null, mappedAddressBytes, -1);
		Assertions.assertTrue(IpAddressRange.parse("192.0.2.0/24").contains(mappedAddress));
		Assertions.assertFalse(IpAddressRange.parse("192.0.3.0/24").contains(mappedAddress));
		Assertions.assertFalse(IpAddressRange.parse("::/0").contains(mappedAddress));
		// An IPv4-compatible address (deprecated) is IPv6, not IPv4.
		Assertions.assertFalse(IpAddressRangeTest.isInRange("192.0.2.0/24", "::192.0.2.1"));
	}

	/**
	 * Invalid ranges are refused, with the range in the message.
	 */
	@Test
	@DisplayName("invalid ranges are refused")
	public void testInvalidRanges() {
		for (final String blankRange : List.of("", " ")) {
			final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> IpAddressRange.parse(blankRange));
			Assertions.assertTrue(exception.getMessage().startsWith("Empty"), exception::getMessage);
		}
		for (final String invalidRange : List.of("/8", "10.0.0.0/", "10.0.0.0/33", "::/129", "10.0.0.0/-1", "10.0.0.0/8/8", "10.0.0.0/a",
				"10.0.0.0/1000", "proxy.example", "proxy.example/24", "10.0.0/8", "[::1]", "[::1]/128", "fe80::1%eth0/64", "::ffff:10.0.0.0/95")) {
			final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> IpAddressRange.parse(invalidRange),
					invalidRange);
			Assertions.assertTrue(exception.getMessage().contains(invalidRange), exception::getMessage);
		}
		Assertions.assertThrows(IllegalArgumentException.class, () -> IpAddressRange.parse(null));
	}

}
