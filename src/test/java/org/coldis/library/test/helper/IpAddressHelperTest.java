package org.coldis.library.test.helper;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.List;

import org.coldis.library.helper.IpAddressHelper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * IP address helper: literals and public addresses.
 */
@DisplayName("IP address helper")
public class IpAddressHelperTest {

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
	 * IP address literals: IPv4, IPv6 (brackets and zones left out), IPv4-mapped
	 * as IPv4; anything else, names included, is not a literal.
	 */
	@Test
	@DisplayName("literals are parsed without lookups; anything else is not a literal")
	public void testParseIpAddressLiteral() {
		Assertions.assertEquals("192.0.2.1", IpAddressHelperTest.parseValidAddress(" 192.0.2.1 ").getHostAddress());
		Assertions.assertEquals("0.0.0.0", IpAddressHelperTest.parseValidAddress("0.0.0.0").getHostAddress());
		Assertions.assertEquals("255.255.255.255", IpAddressHelperTest.parseValidAddress("255.255.255.255").getHostAddress());
		Assertions.assertEquals("0:0:0:0:0:0:0:1", IpAddressHelperTest.parseValidAddress("::1").getHostAddress());
		Assertions.assertEquals("0:0:0:0:0:0:0:0", IpAddressHelperTest.parseValidAddress("::").getHostAddress());
		Assertions.assertEquals("0:0:0:0:0:0:0:1", IpAddressHelperTest.parseValidAddress("[::1]").getHostAddress());
		Assertions.assertEquals("fe80:0:0:0:0:0:0:1", IpAddressHelperTest.parseValidAddress("fe80::1%eth0").getHostAddress());
		Assertions.assertEquals("fe80:0:0:0:0:0:0:1", IpAddressHelperTest.parseValidAddress("[fe80::1%25]").getHostAddress());
		Assertions.assertEquals("2001:db8:1:2:3:4:5:6", IpAddressHelperTest.parseValidAddress("2001:DB8:1:2:3:4:5:6").getHostAddress());
		Assertions.assertEquals("2001:db8:0:0:0:0:0:0", IpAddressHelperTest.parseValidAddress("2001:db8::").getHostAddress());
		Assertions.assertEquals("1:2:3:4:5:6:7:0", IpAddressHelperTest.parseValidAddress("1:2:3:4:5:6:7::").getHostAddress());
		Assertions.assertEquals("0:0:0:0:0:0:c000:201", IpAddressHelperTest.parseValidAddress("::192.0.2.1").getHostAddress());
		Assertions.assertEquals("64:ff9b:0:0:0:0:c000:201", IpAddressHelperTest.parseValidAddress("64:ff9b::192.0.2.1").getHostAddress());
		// IPv4-mapped IPv6 is IPv4.
		final InetAddress mappedAddress = IpAddressHelperTest.parseValidAddress("::ffff:192.0.2.1");
		Assertions.assertInstanceOf(Inet4Address.class, mappedAddress);
		Assertions.assertEquals("192.0.2.1", mappedAddress.getHostAddress());
		Assertions.assertEquals("192.0.2.1", IpAddressHelperTest.parseValidAddress("::ffff:c000:201").getHostAddress());
		// Not literals.
		for (final String notLiteral : List.of("", " ", "localhost", "example.com", "garbage", "192.0.2", "127.1", "192.0.2.256", "192.0.2.1.5",
				"010.0.0.1", "0x7f.0.0.1", "192.0.2.1:8080", "192.0.2.1%eth0", "[192.0.2.1", "1:2:3:4:5:6:7:8:9", "1::2::3", ":::", ":1::",
				"1:2:3:4:5:6:7:8::", "12345::", "g::1", "::192.0.2.1:1", "192.0.2.1::", "%eth0", "[]", "-1.0.0.0", "2001:db8::/32", "192.0.2.1/32")) {
			Assertions.assertNull(IpAddressHelper.parseIpAddressLiteral(notLiteral), notLiteral);
		}
		Assertions.assertNull(IpAddressHelper.parseIpAddressLiteral(null));
	}

	/**
	 * Public addresses: valid literals outside the private, loopback, link-local,
	 * any-local and IPv6 unique local ranges.
	 */
	@Test
	@DisplayName("public addresses exclude private, loopback, link-local, any-local and unique local ones")
	public void testIsPublicIpAddress() {
		for (final String publicAddress : List.of("203.0.113.1", " 8.8.8.8 ", "2001:db8::1", "[2001:db8::1]", "2606:4700::1111", "::ffff:203.0.113.1",
				"100.64.0.1", "172.32.0.1", "fbff::1", "fe00::1")) {
			Assertions.assertTrue(IpAddressHelper.isPublicIpAddress(publicAddress), publicAddress);
		}
		for (final String nonPublicAddress : List.of("10.0.0.1", "172.16.0.1", "172.31.255.255", "192.168.1.1", "127.0.0.1", "169.254.1.1", "0.0.0.0",
				"::1", "::", "fe80::1", "fe80::1%eth0", "fc00::1", "fd12:3456::1", "::ffff:10.0.0.1", "::ffff:127.0.0.1", "fec0::1")) {
			Assertions.assertFalse(IpAddressHelper.isPublicIpAddress(nonPublicAddress), nonPublicAddress);
		}
		for (final String notAddress : List.of("", "garbage", "localhost", "127.1", "010.0.0.1", "203.0.113.1/32")) {
			Assertions.assertFalse(IpAddressHelper.isPublicIpAddress(notAddress), notAddress);
		}
		Assertions.assertFalse(IpAddressHelper.isPublicIpAddress(null));
	}

}
