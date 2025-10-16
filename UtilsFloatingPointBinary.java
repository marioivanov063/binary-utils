import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UtilsFloatingPointBinary {
	private static final String integralAndFractional = "^(\\d*)(?:\\.(\\d+))?$";

	public static void main(String[] args) {
		//"1701411834604692317316873037158841057280.0000000000000000000000000000000000000000000024522723125684298741165267707573532297404583982839026005748694968071343947002560526016168296337127685546875"
		//"0.0312499995343387126922607421875"
		//"1.9999999701976776123046875"
		//"134217724.45"
		//"57896044618658097711785492504343953926634992332820282019728792003956564819967.45"
		//"0.00000000000000000000000000000000000001175494333306056703908523150675625886694713915768813248052304559315063710832338639278304981417022645473480224609375"
		//"0.0000000000000000000000000000000000000000000024522723125684298741165267707573532297404583982839026005748694968071343947002560526016168296337127685546875"
		//"0.0000000000000000000000000000000000000117549431578982589984830976412900609557076227476553897459585741235171016220995010570504746283404529094696044921875 N[Sum[2^(-n), {n, 127, 151}],130]"
		//"0.00000000000000000000000000000000000002350988561514728583455765982071533026645717985517980855365926236850006129930346077117064851336181163787841796875 N[Sum[2^(-n), {n, 126, 149}],130]"
		//"0.00000000000000000000000000000000000000000000137940317581974180419054630855101119172900784903469521282336409195401309701889402958840946666896343231201171875 N[Sum[2^(-n), {n, 150, 155}],130]"
		//"2381976568446569244243622252022377480192 N[Sum[2^(n), {n, 128, 130}],130]"
		//"170141183460469231731687303715884105728 N[Sum[2^(n), {n, 127, 127}],130]"
		//"340282326356119256160033759537265639424 N[Sum[2^(n), {n, 104, 127}],130]"
		//"340282356779733661637539395458142568448 N[Sum[2^(n), {n, 103, 127}],130]"
		String num = "340282356779733661637539395458142568448";
					  
		String[] parts = convert(parseNum(num));
		System.out.println(parts[0] + "." + parts[1]);
		System.out.println("Integral part length: " + parts[0].length());
		System.out.println("Fractional part length: " + parts[1].length());
		IEEE754Float f = IEEE754Float.from(num);
		System.out.println(String.format("%s %s %s", f.getSign(), f.getExponent(), f.getSignificand()));
	}
	
	private static StringBuilder iterativeEuclidean(String integralPart) {
		BigInteger n = new BigInteger(integralPart);
		StringBuilder s = new StringBuilder();
		if(n.compareTo(BigInteger.ZERO) == 0)
			return s.append(0);
		while(n.compareTo(BigInteger.ZERO) > 0) {
			s.append(n.remainder(BigInteger.TWO));
			n = n.divide(BigInteger.TWO);
		}
		return reverse(s);
	}
	
	private static StringBuilder iterativeEuclideanFractional(String fractionalPart, int integralSize) {
		int bound = 149 + 23; //1 guard bit + 5 sticky bits
		/*
		 * we know for sure that exp > 0
		 * - the significand won't contain fractional bits 
		if(23 - (integralSize - 1) <= 0)
			return new StringBuilder(0);*/
		BigDecimal n = 
				new BigDecimal(fractionalPart)
					.divide(BigDecimal.TEN.pow(fractionalPart.length()));
		/*pads with zeros if guard bit and sticky bits are zero
		 guard and sticky bits are used for rounding purposes*/
		
		StringBuilder s = new StringBuilder();
		if(n.compareTo(BigDecimal.ZERO) == 0)
			return s.append(0);
		int i = 0;
		while(i++ < bound) {
			n = n.multiply(BigDecimal.TWO);
			if(n.setScale(0, RoundingMode.FLOOR).compareTo(BigDecimal.ONE) < 0) 
				s.append("0");
			else {
				n = n.subtract(BigDecimal.ONE);
				s.append("1");
			}
		}
		return s;
	}
	
	private static StringBuilder reverse(StringBuilder s) {
		for(int i = 0; i < s.length() / 2; i++) {
			char c = s.charAt(i);
			s.setCharAt(i, s.charAt(s.length() - i - 1));
			s.setCharAt(s.length() - i - 1, c);
		}
		return s;
	}
	
	private static String[] convert(String[] parts) {
		StringBuilder intp = iterativeEuclidean(parts[0]);
		StringBuilder frc = iterativeEuclideanFractional(parts[1], intp.length());
		
		/*iterativeEuclidean(Integer.parseInt(parts[1]), parts[1].length(), parts[0]);*/
		/*periodicDetectionEuclidian(new Product(new BigDecimal(parts[1]), parts[1].length()), 1);*/
		return new String[]{intp.toString(), frc.toString()};
	}
	
	private static String[] parseNum(String number) {
		if(!Pattern.matches(integralAndFractional, number)) 
			throw new IllegalArgumentException("Invalid number");
		
		Matcher matcher = Pattern.compile(integralAndFractional).matcher(number);
		if(matcher.find()) {
			String integralPart = matcher.group(1) == null ? "0" : matcher.group(1);
			String fractionalPart = matcher.group(2) == null ? "0" : matcher.group(2);
			return new String[] {integralPart, fractionalPart};
		}
		throw new IllegalArgumentException("??");
	}
	
	private static String[] normalize(String[] parts) {
		String frc = parts[1];
		String intg = parts[0];
		if(frc.equals("0") && intg.equals("0"))
			return parts;
		if(intg.length() >= 24) {
			//significand will contain only bits from the integral part
			//exp > 0 -> integralSize - 1
		}
		else if(intg.equals("0")){
			normalizeFrac(frc);
			//significand will contain only bits from the fractional part
			//exp < 0 -> from left to right loop through the fractional part
			//to find the first 1, each movement to the right is like 
			// adding a -1 to the exp
			
		}
		else {
			//significand will contain bits both from the fractional and integral part
			//exp > 0 -> integralSize - 1
		}
		return null;
	}

	private static void normalizeFrac(String frc) {
		int exp = 0;
		for(int i = 0; i < frc.length(); i++) {
			if(frc.charAt(i) == '1') {
				exp = -i - 1;
				break;
			}
		}

		if(exp <= -150)//flush to zero
			return;
		//-1 <= exp <= -126 -> normalizable
		//-127 <= exp <= -127 - 23 -> denormalized
		
		//-exp + 1 is the index of msb of significand
		String significandPlusRoundingBits =
			frc.substring(-exp + 1, frc.length());
		//roundNearestTiesEven(significandPlusRoundingBits);
	}
	
	/*private static String roundNearestTiesEven(String part) {
		StringBuilder signficand = new StringBuilder(part.substring(0, 24));
		char lastSignificandBit = part.charAt(23);
		char guardBit = part.charAt(24);
		if(guardBit == '0');
			//round down
		else if(stickyBitsPresent(25, part.length(), part) 
				|| lastSignificandBit == '1');
		    //round up
		else
			//round down
		return part;
	}

	private static boolean stickyBitsPresent(int i, int length, String part) {
		for(int j = i; j < length; j++)
			if(part.charAt(j) == '1')
				return true;
		return false;
	}*/

}
