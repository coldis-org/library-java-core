package org.coldis.library.helper;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;

import org.apache.commons.validator.routines.InetAddressValidator;

/**
 * IP address helper: parses IP address literals without ever looking a name up,
 * and tells public addresses apart.
 */
public class IpAddressHelper {

	/**
	 * Converts an IPv4-mapped IPv6 address ({@code ::ffff:192.0.2.1}) to its IPv4
	 * address.
	 *
	 * @param  address Address.
	 * @return         The IPv4 address, if the address is IPv4-mapped; otherwise
	 *                 the address itself.
	 */
	static InetAddress unmapIpv4MappedAddress(
			final InetAddress address) {
		InetAddress unmappedAddress = address;
		if (address instanceof Inet6Address) {
			final byte[] addressBytes = address.getAddress();
			boolean isIpv4Mapped = (addressBytes[10] == (byte) 0xFF) && (addressBytes[11] == (byte) 0xFF);
			for (Integer byteIndex = 0; byteIndex < 10; byteIndex++) {
				isIpv4Mapped = isIpv4Mapped && (addressBytes[byteIndex] == 0);
			}
			if (isIpv4Mapped) {
				try {
					unmappedAddress = InetAddress.getByAddress(Arrays.copyOfRange(addressBytes, 12, 16));
				}
				catch (final UnknownHostException exception) {
					throw new IllegalStateException("Four bytes are always a valid IPv4 address.", exception);
				}
			}
		}
		return unmappedAddress;
	}

	/**
	 * Parses an IP address literal, without ever looking a name up: the text is
	 * validated as an IPv4 literal (four decimal octets without leading zeros) or
	 * an IPv6 literal ({@link InetAddressValidator}) before it is parsed.
	 * Surrounding blanks, brackets ({@code [::1]}) and an IPv6 zone
	 * ({@code fe80::1%eth0}) are left out; a prefix length ({@code /64}) is not a
	 * literal. An IPv4-mapped IPv6 address comes back as IPv4.
	 *
	 * @param  text Text.
	 * @return      The address, or {@code null} if the text is not an IP address
	 *              literal.
	 */
	public static InetAddress parseIpAddressLiteral(
			final String text) {
		InetAddress address = null;
		if (text != null) {
			String literal = text.strip();
			if (literal.startsWith("[") && literal.endsWith("]")) {
				literal = literal.substring(1, literal.length() - 1);
			}
			final Integer zoneIndex = literal.indexOf('%');
			if (literal.contains(":") && (zoneIndex >= 0)) {
				literal = literal.substring(0, zoneIndex);
			}
			if (!literal.contains("/") && InetAddressValidator.getInstance().isValid(literal)) {
				try {
					address = IpAddressHelper.unmapIpv4MappedAddress(InetAddress.getByName(literal));
				}
				catch (final UnknownHostException exception) {
					throw new IllegalStateException("A validated IP address literal could not be parsed: " + literal, exception);
				}
			}
		}
		return address;
	}

	/**
	 * If a text is a public IP address: a valid literal
	 * ({@link #parseIpAddressLiteral(String)}) that is not site-local (private),
	 * loopback, link-local, the any-local (wildcard) address or an IPv6 unique
	 * local address ({@code fc00::/7}). An IPv4-mapped IPv6 address is checked as
	 * IPv4. Other special-purpose ranges, such as the shared address space of
	 * carrier-grade NAT ({@code 100.64.0.0/10}), documentation ranges and
	 * multicast, count as public, and so do IPv6 forms that embed an IPv4 address
	 * (IPv4-compatible, NAT64, 6to4). It tells a client's own address from an
	 * internal one; it is not a guard against server-side request forgery. It
	 * differs from {@link IpAddressRange#isNonPublic()} (the blocks a trusted
	 * proxy range may lie in), which leaves out the any-local address and the
	 * deprecated IPv6 site-local block: change both when a block is added.
	 *
	 * @param  text Text.
	 * @return      If the text is a public IP address.
	 */
	public static Boolean isPublicIpAddress(
			final String text) {
		final InetAddress address = IpAddressHelper.parseIpAddressLiteral(text);
		return (address != null) && !(address.isSiteLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
				|| address.isAnyLocalAddress() || ((address instanceof Inet6Address) && ((address.getAddress()[0] & 0xFE) == 0xFC)));
	}

}
