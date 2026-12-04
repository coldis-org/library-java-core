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
	 * If a range contains another range, both parsed.
	 *
	 * @param  addressRange      Address range.
	 * @param  innerAddressRange Range that may be inside it.
	 * @return                   If the range contains the other range.
	 */
	private static boolean isRangeInRange(
			final String addressRange,
			final String innerAddressRange) {
		return IpAddressRange.parse(addressRange).containsRange(IpAddressRange.parse(innerAddressRange));
	}

	/**
	 * The prefix length: as written, the full address length for a single
	 * address, and the IPv4 prefix length for an IPv4-mapped IPv6 range.
	 */
	@Test
	@DisplayName("prefix length of CIDR ranges, single addresses and IPv4-mapped ranges")
	public void testPrefixLength() {
		Assertions.assertEquals(8, IpAddressRange.parse("10.0.0.0/8").getPrefixLength());
		Assertions.assertEquals(0, IpAddressRange.parse("0.0.0.0/0").getPrefixLength());
		Assertions.assertEquals(32, IpAddressRange.parse("192.0.2.1").getPrefixLength());
		Assertions.assertEquals(128, IpAddressRange.parse("::1").getPrefixLength());
		Assertions.assertEquals(10, IpAddressRange.parse("fe80::/10").getPrefixLength());
		Assertions.assertEquals(8, IpAddressRange.parse("::ffff:10.0.0.0/104").getPrefixLength());
		Assertions.assertEquals(32, IpAddressRange.parse("::ffff:192.0.2.1").getPrefixLength());
		Assertions.assertEquals(0, IpAddressRange.parse("::ffff:0.0.0.0/96").getPrefixLength());
	}

	/**
	 * A range contains another when it is of the same family, its prefix is at
	 * least as long and its network address is inside; a range contains itself,
	 * a narrower range never contains a wider one, and an IPv4-mapped IPv6 range
	 * is its IPv4 range.
	 */
	@Test
	@DisplayName("range containment: prefix, network address, family and IPv4-mapped ranges")
	public void testContainsRange() {
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "10.0.0.0/8"));
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "10.20.0.0/16"));
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "10.255.255.255"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "10.0.0.0/7"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "0.0.0.0/0"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "11.0.0.0/16"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("10.20.0.0/16", "10.0.0.0/8"));
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("0.0.0.0/0", "203.0.113.0/24"));
		// Boundaries that do not fall on a byte.
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("172.16.0.0/12", "172.31.0.0/16"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("172.16.0.0/12", "172.32.0.0/16"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("172.16.0.0/12", "172.0.0.0/11"));
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("fc00::/7", "fd12:3456::/32"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("fc00::/7", "fe00::/8"));
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("::1/128", "::1"));
		// Family mismatch, and IPv4-mapped ranges as IPv4.
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("::/0", "10.0.0.0/8"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("0.0.0.0/0", "::1"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("::/0", "::ffff:10.0.0.0/104"));
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "::ffff:10.1.0.0/112"));
		Assertions.assertTrue(IpAddressRangeTest.isRangeInRange("::ffff:10.0.0.0/104", "10.1.0.0/16"));
		Assertions.assertFalse(IpAddressRangeTest.isRangeInRange("10.0.0.0/8", "::ffff:0.0.0.0/100"));
		Assertions.assertFalse(IpAddressRange.parse("10.0.0.0/8").containsRange(null));
	}

	/**
	 * Non-public ranges: inside a private, loopback, link-local or IPv6 unique
	 * local block, single addresses included, IPv4-mapped ranges as IPv4. A
	 * range that only overlaps a block, is wider than it, or is public, any-local
	 * or deprecated site-local is not.
	 */
	@Test
	@DisplayName("non-public ranges: private, loopback, link-local and unique local blocks")
	public void testNonPublicRanges() {
		for (final String nonPublicRange : List.of("10.0.0.0/8", "10.1.0.0/16", "10.0.0.1", "172.16.0.0/12", "172.31.255.0/24", "192.168.0.0/16",
				"192.168.1.1", "127.0.0.0/8", "127.0.0.1", "169.254.0.0/16", "::1", "::1/128", "fe80::/10", "fe80::1", "fc00::/7", "fd00::/8",
				"fd12:3456::1", "::ffff:10.0.0.0/104", "::ffff:192.168.1.1", "::ffff:127.0.0.1")) {
			Assertions.assertTrue(IpAddressRange.parse(nonPublicRange).isNonPublic(), nonPublicRange);
		}
		for (final String publicRange : List.of("0.0.0.0/0", "::/0", "8.0.0.0/7", "10.0.0.0/7", "172.16.0.0/11", "172.32.0.0/16", "192.168.0.0/15",
				"203.0.113.1", "100.64.0.0/10", "169.254.0.0/15", "fe80::/9", "fc00::/6", "2001:db8::/32", "2001:db8::1", "0.0.0.0", "::",
				"fec0::/10", "::ffff:0.0.0.0/96", "::ffff:203.0.113.1", "::ffff:10.0.0.0/103", "::10.0.0.1")) {
			Assertions.assertFalse(IpAddressRange.parse(publicRange).isNonPublic(), publicRange);
		}
		Assertions.assertEquals(8, IpAddressRange.NON_PUBLIC_ADDRESS_RANGES.size());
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
