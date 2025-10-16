import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class IEEE754Float {
	private FixedPointNumber number;
	private String significand;
	private String exponent;
	
	private IEEE754Float(FixedPointNumber fixedPointNotation) {
		this.number = fixedPointNotation;
	}

	public static IEEE754Float from(String number) {
		return toIEEE754Float(number);
	}
	
	public FixedPointNumber getNumber() {
		return number;
	}
	
	public String getSignificand() {
		return significand;
	}
	
	public String getExponent() {
		return exponent;
	}
	
	public String getSign() {
		return !number.sign ? "0" : "1";
	}

	private static IEEE754Float toIEEE754Float(String number) {
		IEEE754Float f = new IEEE754Float(new FixedPointNumber(number));
		System.out.println(f.number);
		return normalize(f);
	}
	
	private static IEEE754Float normalize(IEEE754Float f) {
		StringBuilder frc = f.getNumber().fractionalPart;
		StringBuilder intg = f.getNumber().integralPart;
		if(frc.toString().equals("0") && intg.toString().equals("0"))
			return flushToZero(f);
		if(!intg.toString().equals("0")) {
			//significand will contain only bits from the integral part
			//exp > 0 -> integralSize - 1
			n1(f);
		}
		else {
			n2(f);
			//significand will contain only bits from the fractional part
			//exp < 0 -> from left to right loop through the fractional part
			//to find the first 1, each movement to the right is like 
			// adding a -1 to the exp
		}
		return f;
	}
	
	private static void n1(IEEE754Float f) {
		int lastSignificandBit = 23;
		int firstSignificandBit = 1;
		int guardBit = lastSignificandBit + 1;
		boolean stickyBits = stickyBitsPresent(guardBit + 1, f);
		int exp = f.getNumber().getIntegralLength() - 1;
		StringBuilder s = roundNearestTiesEven(exp, 
				lastSignificandBit, 
				guardBit, 
				stickyBits,					
				f);
		String significand = s.substring(firstSignificandBit, lastSignificandBit + 1);
		f.significand = significand;
	}

	private static void n2(IEEE754Float f) {
		int exp = -150;
		for(int i = 0; i < f.getNumber().getFractionalLength(); i++) {
			if(f.getNumber().fractionalPart.charAt(i) == '1') {
				exp = -i - 1;
				break;
			}
		}
		if(exp < -150){
			//flush to zero
			flushToZero(f);
			return;
		}
		//-1 <= exp <= -126 -> normalizable
				//-127 <= exp <= -127 - 22 -> denormalized
				//-exp + 1 is the index of msb of significand
		int firstSignificandBit = 0;
		int lastSignificandBit = 0;
		if(exp < -126) { 
			firstSignificandBit = 127;
			lastSignificandBit = firstSignificandBit + 22;
		}
		else {
			firstSignificandBit = -exp + 1;
			lastSignificandBit = -exp + 23;
		}
		
		/*String significandPlusRoundingBits =
			frc.substring(-exp + 1, frc.length());*/
		//the length of the integral part is included in the calculation (zero based)
		int guardBit = lastSignificandBit + 1;
		boolean stickyBits = 
				stickyBitsPresent(guardBit + 1, f);
		StringBuilder s = roundNearestTiesEven(exp, lastSignificandBit, guardBit, stickyBits, f);
		String significand = s.substring(firstSignificandBit, lastSignificandBit + 1);
		f.significand = significand;
	}
	
	private static StringBuilder roundNearestTiesEven(int exp, int lastSignificandBit, int guardBit, boolean stickyBits, IEEE754Float f) {
		/*
		 * The parameters lastSignificandBit, guardBit, stickyBits, need to 
		 * be evaluated based on the idea that, we combine both the integral
		 * and the fractional part, and using the parameters we'll know what is
		 * the bit we have to add 1 to (lastSignificandBit), in case of rounding up. 
		 * The rounding could produce a carry propagating to the integral part.
		 * the exponent can also be influenced.
		 */
		StringBuilder n = 
				new StringBuilder(f.getNumber().integralPart.toString() + f.getNumber().fractionalPart.toString());
		if(n.charAt(guardBit) == '1' && (stickyBits || n.charAt(lastSignificandBit) == '1')){
			exp = roundUp(exp, lastSignificandBit, n);
			System.out.println("Round up");
		}
		biasExponent(exp, f);
		return n;
	}
	
	private static void biasExponent(int exp, IEEE754Float f) {
		if(exp < -126) { f.exponent = "0"; return;}
		exp = exp + 127;
		f.exponent = FixedPointNumber.iterativeEuclidean(String.valueOf(exp)).toString();
		
	}
	
	private static int roundUp(int exp, int lastSignificandBit, StringBuilder n) {
		/*rounding up starts from the 22nd bit of the significand. This is
		 *because we know that the 23rd bit is 1, so 1 + 1 is 0 with carry 1
		 *that propagates to the 22nd bit. As long as the sum of the current
		 *bit considered and the carry from the previous sum is 1, we keep 
		 *rounding. An increment in the exponent occurs whenever the sum between
		 *the first bit of the significand and a carry from the previous sum is
		 *equal to 0 plus a carry of 1. 
		 */
		byte carry = 1;
		int i;
		for(i = lastSignificandBit; i >= lastSignificandBit - 22; i--) {
			char c = n.charAt(i);
			char sum = (char)(((c - '0') ^ carry) + '0');
			n.setCharAt(i, sum);
			carry = (byte)(((c - '0') & carry));
			if(carry == 0)
				break;
		}
		return carry == 1 ? exp + 1 : exp;
	}

	private static IEEE754Float flushToZero(IEEE754Float f) {
		f.significand = "00000000000000000000000";
		f.exponent = "0";
		return f;
	}
	
	private static boolean stickyBitsPresent(int i, IEEE754Float f) {
		StringBuilder s = 
				new StringBuilder(f.getNumber().integralPart.toString() + f.getNumber().fractionalPart.toString());
		for(int j = i; j < s.length(); j++)
			if(s.charAt(j) == '1')
				return true;
		return false;
	}

	/*private static StringBuilder iterativeEuclidean(int integralPart) {
		int n = integralPart;
		StringBuilder s = new StringBuilder();
		if(n == 0)
			return s.append(0);
		while(n > 0) {
			s.append(n % 2);
			n = n / 2;
		}
		return reverse(s);
	}
	
	private static StringBuilder iterativeEuclidean(int fractionalPart, int size) {
		StringBuilder stringBuilder = new StringBuilder();
		int i = 0;
		while(fractionalPart != 0 && i++ <= 23) {
			fractionalPart = fractionalPart * 2;
			int bit = (int)(fractionalPart / Math.pow(10, size));
			stringBuilder.append(bit);
			fractionalPart = (int)(fractionalPart % Math.pow(10, size));
		}
		return stringBuilder;
	}*/
	
	static class FixedPointNumber{
		private StringBuilder integralPart;
		private StringBuilder fractionalPart;
		boolean sign;
		private static final String integralAndFractional = "^([-+]?)(\\d*)(?:\\.(\\d+))?$";
		
		private FixedPointNumber(String number) {
			init(number);
		}
		
		private void init(String number) {
			convert(parseNum(number));
		}
		
		private void convert(String[] parts) {
			sign = Boolean.valueOf(parts[0]);
			integralPart = iterativeEuclidean(parts[1]);
			fractionalPart = iterativeEuclideanFractional(parts[2], integralPart.length());
		}
		
		private StringBuilder iterativeEuclideanFractional(String fractionalPart, int integralSize) {
			int bound = 149 + 23; //1 guard bit + 5 sticky bits
			BigDecimal n = 
					new BigDecimal(fractionalPart)
						.divide(BigDecimal.TEN.pow(fractionalPart.length()));
			/*pads with zeros if guard bit and sticky bits are zero
			 guard and sticky bits are used for rounding purposes*/
			Fraction f = Fraction.fromDecimal(fractionalPart);
			if(f.getNum().equals(BigInteger.ZERO)) return new StringBuilder("0");
			
			StringBuilder s = new StringBuilder();
			/*if(n.compareTo(BigDecimal.ZERO) == 0)
				return s.append(0);*/
			int i = 0;
			/*while(i++ < bound) {
				n = n.multiply(BigDecimal.TWO);
				System.out.println(n);
				if(n.setScale(0, RoundingMode.FLOOR).compareTo(BigDecimal.ONE) < 0) 
					s.append("0");
				else {
					n = n.subtract(BigDecimal.ONE);
					s.append("1");
				}
			}*/
			while(i++ < bound) {
				f.byTwo();
				if(f.isGreaterThanOne())s.append("1");
				else s.append(0);
				System.out.println(f.getNum() + " / " + f.getDen());
			}
			return s;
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
		
		private String[] parseNum(String number) {
			if(!Pattern.matches(integralAndFractional, number)) 
				throw new IllegalArgumentException("Invalid number");
			
			Matcher matcher = Pattern.compile(integralAndFractional).matcher(number);
			if(!matcher.find()) 
				throw new IllegalArgumentException("??");
			boolean sign = matcher.group(1) == "-";			
			String integralPart = matcher.group(2) == null ? "0" : matcher.group(2);
			String fractionalPart = matcher.group(3) == null ? "0" : matcher.group(3);
			return new String[] {String.valueOf(sign), integralPart, fractionalPart};
		}
		
		private static StringBuilder reverse(StringBuilder s) {
			for(int i = 0; i < s.length() / 2; i++) {
				char c = s.charAt(i);
				s.setCharAt(i, s.charAt(s.length() - i - 1));
				s.setCharAt(s.length() - i - 1, c);
			}
			return s;
		}

		public int getIntegralLength() {
			return integralPart.length();
		}

		public int getFractionalLength() {
			return fractionalPart.length();
		}
		
		@Override
		public String toString() {
			return String.format("%s%s.%s", sign ? "-" : "", integralPart, fractionalPart);
		}
	}
}
