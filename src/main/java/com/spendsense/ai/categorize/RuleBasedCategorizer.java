package com.spendsense.ai.categorize;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class RuleBasedCategorizer {

    private static final Map<String, List<String>> KEYWORDS = new LinkedHashMap<>();

    static {
        KEYWORDS.put("Food", List.of(
                "swiggy", "zomato", "blinkit", "zepto", "instamart", "dinner", "lunch", "breakfast",
                "coffee", "tea", "chai", "cafe", "starbucks", "restaurant", "pizza", "burger",
                "biryani", "groceries", "grocery", "milk", "vegetables", "fruits", "snack", "bakery",
                "bigbasket", "dmart", "food"));
        KEYWORDS.put("Transport", List.of(
                "uber", "ola", "rapido", "metro", "bus", "train", "irctc", "flight", "indigo",
                "petrol", "diesel", "fuel", "toll", "fastag", "parking", "auto", "cab", "taxi", "commute"));
        KEYWORDS.put("Rent", List.of(
                "rent", "landlord", "flat", "apartment", "pg", "hostel", "lease", "maintenance", "brokerage"));
        KEYWORDS.put("Bills", List.of(
                "electricity", "power", "water", "gas", "cylinder", "wifi", "broadband", "jio",
                "airtel", "vi", "bsnl", "recharge", "mobile", "phone", "bill", "insurance", "emi", "internet"));
        KEYWORDS.put("Shopping", List.of(
                "amazon", "flipkart", "myntra", "ajio", "meesho", "nykaa", "clothes", "shoes",
                "shirt", "jeans", "laptop", "headphones", "electronics", "mall", "shopping", "ikea"));
        KEYWORDS.put("Entertainment", List.of(
                "netflix", "prime", "hotstar", "spotify", "youtube", "movie", "cinema", "pvr",
                "inox", "bookmyshow", "concert", "game", "steam", "playstation", "outing"));
        KEYWORDS.put("Health", List.of(
                "pharmacy", "medicine", "apollo", "pharmeasy", "1mg", "hospital", "doctor",
                "clinic", "dentist", "lab", "test", "gym", "cult", "fitness", "health"));
        KEYWORDS.put("Education", List.of(
                "course", "udemy", "coursera", "book", "books", "tuition", "college", "school",
                "exam", "certification", "stationery", "notebook", "fee", "education"));
    }

    public CategorySuggestion suggest(String description, List<String> userCategories) {
        String normalized = description == null ? "" : description.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : KEYWORDS.entrySet()) {
            String target = entry.getKey();
            if (containsIgnoreCase(userCategories, target)) {
                for (String kw : entry.getValue()) {
                    if (matchesWord(normalized, kw)) {
                        String matchedName = findExact(userCategories, target);
                        return new CategorySuggestion(matchedName, "RULES_FALLBACK", 0.75,
                                "Matched keyword '" + kw + "'");
                    }
                }
            }
        }
        String fallback = containsIgnoreCase(userCategories, "Other")
                ? findExact(userCategories, "Other")
                : (userCategories.isEmpty() ? "Other" : userCategories.get(0));
        return new CategorySuggestion(fallback, "RULES_FALLBACK", 0.3, "No keyword match; defaulted to " + fallback);
    }

    private boolean matchesWord(String text, String keyword) {
        return text.matches(".*\\b" + java.util.regex.Pattern.quote(keyword) + "\\b.*");
    }

    private boolean containsIgnoreCase(List<String> list, String target) {
        return list.stream().anyMatch(item -> item.equalsIgnoreCase(target));
    }

    private String findExact(List<String> list, String target) {
        return list.stream()
                .filter(item -> item.equalsIgnoreCase(target))
                .findFirst()
                .orElse(target);
    }
}
