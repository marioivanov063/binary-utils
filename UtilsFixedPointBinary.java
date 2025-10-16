import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UtilsFixedPointBinary {
	private static final String integralAndFractional = "^(\\d*)(?:\\.(\\d+))?$";
	private static Map<Product, Integer> products = new HashMap<>();
	
	public static void main(String[] args) {
		/*float a = 0.9952f;
		float b = a * 2;
		System.out.println(b); //1.9904
		int intB = (int)b; //1
		System.out.println(intB); //1
		System.out.println(b - intB); //0.99039996
		System.out.println(0.9904f == (b - intB));//false
		System.out.println(String.valueOf(b - intB));*/
		System.out.println(20891005.59765625f);
		System.out.println(toFixedPointBinary(/*"0.999999940395355224609375"*/"0.00034"));
		
		//IEEE754Float f = IEEE754Float.from("3.4");
	}
	
	public static String toFixedPointBinary(String number) {
		//parsing and separating integral from fractional part
		//executing Euclidean algorithm on both parts
		//merging both parts and returning the result
		
		return merge(convert(parseNum(number)));
	}
	
	private static String merge(String[] parts) {
		return parts[0] + "." + parts[1];
	}
	
	private static String[] convert(String[] parts) {
		StringBuilder intp = iterativeEuclidean(parts[0]);
		
		StringBuilder frc = 
				periodicDetectionEuclidian(
						new Product(new BigDecimal(parts[1]).divide(BigDecimal.TEN.pow(parts[1].length())), 
						parts[1].length()), 1);
		
		/*iterativeEuclidean(Integer.parseInt(parts[1]), parts[1].length(), parts[0]);*/
		/*periodicDetectionEuclidian(new Product(new BigDecimal(parts[1]), parts[1].length()), 1);*/
		return new String[]{intp.toString(), frc.toString()};
	}	
	
	private static String[] parseNum(String number) {
		if(!Pattern.matches(integralAndFractional, number)) 
			throw new IllegalArgumentException("Invalid number");
		
		Matcher matcher = Pattern.compile(integralAndFractional).matcher(number);
		if(matcher.find()) {
			String integralPart = matcher.group(1);
			String fractionalPart = matcher.group(2);
			return new String[] {integralPart, fractionalPart};
		}
		throw new IllegalArgumentException("??");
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
	
	private static StringBuilder periodicDetectionEuclidian(Product p, int i) {
		StringBuilder s = new StringBuilder().append(p.msd);
		if(p.fractionalPart.compareTo(BigDecimal.ZERO) == 0)
			return s;
		products.put(p, p.msd);
		Product next = new Product(p.fractionalPart, p.size);
		if(products.get(next) == null) {
			p.next = next;
			return s.append(periodicDetectionEuclidian(p.next, ++i));
		}
		return s.append(next.msd).append(findPeriodic(next));
	}
	
	//For integral part
	/*private static StringBuilder iterativeEuclidean(String integralPart) {
		int n = Integer.parseInt(integralPart);
		StringBuilder s = new StringBuilder();
		if(n == 0)
			return s.append(0);
		while(n > 0) {
			s.append(n % 2);
			n = n / 2;
		}
		return reverse(s);
	}*/
	
	private static StringBuilder findPeriodic(Product p) {
		for(Product p1 : products.keySet()) {
			if(p.equals(p1)) {
				StringBuilder stringBuilder = new StringBuilder(" (");
				while(p1.next != null) {
					p1 = p1.next;
					stringBuilder.append(p1.msd);
				}
				return stringBuilder.append(p.msd).append(")");
			}
		}
		return null;
	}
		
	static class Product{
		/*long*/BigDecimal value;
		/*long*/BigDecimal fractionalPart;
		int msd;
		int size;
		Product next;
		
		Product(/*long*/ BigDecimal n, int size) {
			this.size = size;
			init(n, size);
		}
		
		private void init(/*long*/ BigDecimal n, int size) {
			value = n.multiply(BigDecimal.TWO);//value = n * 2;
			BigDecimal most_significant_bit = value.setScale(0, RoundingMode.FLOOR);//msd = (int)(value / Math.pow(10, size));
			msd = most_significant_bit.intValue();
			if(msd < 1)
				fractionalPart = value;
			else 
				fractionalPart = value.subtract(BigDecimal.ONE);
			//fractionalPart = (long)(value % Math.pow(10, size));
		}
		
		@Override
		public int hashCode() {
			final int prime = 31;
			int result = 1;
			result = (int)(prime * result + value.intValue());
			return result;
		}
		@Override
		public boolean equals(Object obj) {
			if (this == obj)
				return true;
			if (!(obj instanceof UtilsFixedPointBinary.Product))
				return false;
			Product other = (Product) obj;
			if (value.compareTo(other.value) == 0)
				return true;
			return false;
		}
	}
	
	private static StringBuilder recursiveEuclidean(int fractionalPart, int size) {
		if(fractionalPart == 0)
			return new StringBuilder();
		fractionalPart = fractionalPart * 2;
		int bit = (int)(fractionalPart / Math.pow(10, size));
		return new StringBuilder().append(bit)
				.append(recursiveEuclidean((int)(fractionalPart % Math.pow(10, size)), size));		
	}
	
	//For fractional part
	private static StringBuilder iterativeEuclidean(int fractionalPart, int size, String intp) {
		StringBuilder stringBuilder = new StringBuilder();
		int integralPart = Integer.parseInt(intp);
		int i = 0;
		int bound = (23 - (intp.length() - 1)) + 6; // 1 guard bit plus 5 sticky bits
		if(fractionalPart == 0)
			return stringBuilder.append(0);
		while(/*fractionalPart != 0 &&*/ i++ < bound) {
			fractionalPart = fractionalPart * 2;
			int bit = (int)(fractionalPart / Math.pow(10, size));
			stringBuilder.append(bit);
			fractionalPart = (int)(fractionalPart % Math.pow(10, size));
		}
		return stringBuilder;
	}
	
	private static StringBuilder reverse(StringBuilder s) {
		for(int i = 0; i < s.length() / 2; i++) {
			char c = s.charAt(i);
			s.setCharAt(i, s.charAt(s.length() - i - 1));
			s.setCharAt(s.length() - i - 1, c);
		}
		return s;
	}
}
