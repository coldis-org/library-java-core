package org.coldis.library.helper;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;

/**
 * One IP address range: a CIDR range ({@code 10.0.0.0/8}, {@code fd00::/8}) or a
 * single address ({@code 192.0.2.1}, {@code ::1}). IPv4-mapped IPv6 addresses
 * ({@code ::ffff:192.0.2.1}) are treated as IPv4, in ranges and in the
 * addresses checked against them.
 */
public class IpAddressRange {

	/**
	 * Bits of an IPv4 address.
	 */
	public static final Integer IPV4_ADDRESS_BITS = 32;

	/**
	 * Bits of an IPv6 address.
	 */
	public static final Integer IPV6_ADDRESS_BITS = 128;

	/**
	 * Bits an IPv4-mapped IPv6 address puts before the IPv4 address.
	 */
	private static final Integer IPV4_MAPPED_PREFIX_BITS = 96;

	/**
	 * Prefix length of a CIDR range.
	 */
	private static final Pattern PREFIX_LENGTH_PATTERN = Pattern.compile("[0-9]{1,3}");

	/**
	 * Network address of the range (host bits cleared).
	 */
	private final byte[] networkAddressBytes;

	/**
	 * Prefix length of the range, in bits.
	 */
	private final Integer prefixLength;

	/**
	 * Text the range was parsed from.
	 */
	private final String addressRangeText;

	/**
	 * Range from its network address and prefix length.
	 *
	 * @param networkAddressBytes Network address (host bits are cleared here).
	 * @param prefixLength        Prefix length, in bits.
	 * @param addressRangeText    Text the range was parsed from.
	 */
	private IpAddressRange(final byte[] networkAddressBytes, final Integer prefixLength, final String addressRangeText) {
		this.networkAddressBytes = IpAddressRange.clearHostBits(networkAddressBytes, prefixLength);
		this.prefixLength = prefixLength;
		this.addressRangeText = addressRangeText;
	}

	/**
	 * Clears the bits after the prefix of an address.
	 *
	 * @param  addressBytes Address.
	 * @param  prefixLength Prefix length, in bits.
	 * @return              A copy of the address with the bits after the prefix
	 *                      cleared.
	 */
	private static byte[] clearHostBits(
			final byte[] addressBytes,
			final Integer prefixLength) {
		final byte[] maskedAddressBytes = Arrays.copyOf(addressBytes, addressBytes.length);
		for (Integer byteIndex = 0; byteIndex < maskedAddressBytes.length; byteIndex++) {
			final Integer prefixBitsInByte = Math.max(0, Math.min(Byte.SIZE, prefixLength - (byteIndex * Byte.SIZE)));
			final Integer byteMask = (0xFF << (Byte.SIZE - prefixBitsInByte)) & 0xFF;
			maskedAddressBytes[byteIndex] = (byte) (maskedAddressBytes[byteIndex] & byteMask);
		}
		return maskedAddressBytes;
	}

	/**
	 * Parses an IP address range: a CIDR range ({@code 10.0.0.0/8}) or a single
	 * address ({@code 192.0.2.1}). Host bits set after the prefix are cleared
	 * ({@code 10.1.2.3/8} is {@code 10.0.0.0/8}). An IPv4-mapped IPv6 range
	 * ({@code ::ffff:10.0.0.0/104}) is read as its IPv4 range.
	 *
	 * @param  addressRange                Address range.
	 * @return                             The range.
	 * @throws IllegalArgumentException If the text is not a valid range.
	 */
	public static IpAddressRange parse(
			final String addressRange) {
		final String addressRangeText = StringUtils.strip(addressRange);
		if (StringUtils.isEmpty(addressRangeText)) {
			throw new IllegalArgumentException("Empty IP address range.");
		}
		final String addressText = StringUtils.substringBefore(addressRangeText, "/");
		final String prefixLengthText = (addressRangeText.contains("/") ? StringUtils.substringAfter(addressRangeText, "/") : null);
		if ((addressText.indexOf('%') >= 0) || addressText.startsWith("[")) {
			throw new IllegalArgumentException("Invalid IP address range (no zone or brackets allowed): " + addressRangeText);
		}
		final InetAddress address = IpAddressHelper.parseIpAddressLiteral(addressText);
		if (address == null) {
			throw new IllegalArgumentException("Invalid IP address range (not an IP address literal): " + addressRangeText);
		}
		if ((prefixLengthText != null) && !IpAddressRange.PREFIX_LENGTH_PATTERN.matcher(prefixLengthText).matches()) {
			throw new IllegalArgumentException("Invalid IP address range (prefix length is not a number of up to three digits): " + addressRangeText);
		}
		final boolean isWrittenAsIpv6 = addressText.contains(":");
		final Integer writtenAddressBits = (isWrittenAsIpv6 ? IpAddressRange.IPV6_ADDRESS_BITS : IpAddressRange.IPV4_ADDRESS_BITS);
		final Integer writtenPrefixLength = (prefixLengthText == null ? writtenAddressBits : Integer.valueOf(prefixLengthText));
		if (writtenPrefixLength > writtenAddressBits) {
			throw new IllegalArgumentException(
					"Invalid IP address range (prefix length above " + writtenAddressBits + "): " + addressRangeText);
		}
		final boolean isIpv4Mapped = isWrittenAsIpv6 && (address instanceof Inet4Address);
		if (isIpv4Mapped && (writtenPrefixLength < IpAddressRange.IPV4_MAPPED_PREFIX_BITS)) {
			throw new IllegalArgumentException("Invalid IP address range (an IPv4-mapped range needs a prefix length of at least "
					+ IpAddressRange.IPV4_MAPPED_PREFIX_BITS + "): " + addressRangeText);
		}
		final Integer prefixLength = (isIpv4Mapped ? writtenPrefixLength - IpAddressRange.IPV4_MAPPED_PREFIX_BITS : writtenPrefixLength);
		return new IpAddressRange(address.getAddress(), prefixLength, addressRangeText);
	}

	/**
	 * If the range contains an address. An address of the other family (IPv4 in
	 * an IPv6 range, or the reverse) is not in the range; an IPv4-mapped IPv6
	 * address is checked as IPv4.
	 *
	 * @param  address Address.
	 * @return         If the range contains the address.
	 */
	public boolean contains(
			final InetAddress address) {
		boolean contains = false;
		if (address != null) {
			final byte[] addressBytes = IpAddressHelper.unmapIpv4MappedAddress(address).getAddress();
			contains = (addressBytes.length == this.networkAddressBytes.length)
					&& Arrays.equals(IpAddressRange.clearHostBits(addressBytes, this.prefixLength), this.networkAddressBytes);
		}
		return contains;
	}

	/**
	 * @see java.lang.Object#toString()
	 */
	@Override
	public String toString() {
		return this.addressRangeText;
	}

}
