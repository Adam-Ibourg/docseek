package docseek.analysis;

public class PorterStemmer {

    private static final String VOWELS = "aeiou";

    public String stem(String word) {
        if (word.length() <= 2) return word;     // too short to be stemmed

        // applying phases of porter's algorithm to the word
        word = step1a(word);
        word = step1b(word);
        word = step1c(word);

        return word;
    }

    // first phase of porter's stemming algorithm

    // stemming plurals: first matching suffix wins (the longest one)
    String step1a(String word) {
        // ends with "sses" -> remove the last 2 letters
        if (word.endsWith("sses")) return word.substring(0, word.length()-2);
        // ends with "ies" -> remove the last 2 letters
        if (word.endsWith("ies")) return word.substring(0, word.length()-2);
        // ends with "ss" -> return word unchanged
        if (word.endsWith("ss")) return word;
        // ends with "s" -> remove the last letter
        if (word.endsWith("s")) return word.substring(0, word.length()-1);
        // otherwise return word
        return word;
    }

    // stemming words ending with -ed / -ing
    String step1b(String word) {
        String stem;

        // 1. ends with "eed":
        if (word.endsWith("eed")){
            stem = word.substring(0, word.length()-3);
            if (measure(stem) > 0) return (stem + "ee");
            return word;    // return the word unchanged if measure = 0
        }

        // 2. ends with "ed" and containsVowel(word without "ed")
        if (word.endsWith("ed") && containsVowel(word.substring(0, word.length()-2))){
            stem = word.substring(0, word.length()-2);
        }
        // ends with "ing" and containsVowel(word without "ing"):
        else if (word.endsWith("ing") && containsVowel(word.substring(0, word.length()-3))){
            stem = word.substring(0, word.length()-3);
        }
        else return word;

        // 3. cleanup, reached only if rule 2 removed a suffix
        // stem ends with "at", "bl" or "iz" -> return stem + "e"
        if (stem.endsWith("at") || stem.endsWith("bl") || stem.endsWith("iz")){
            return (stem + "e");
        }
        // endsWithDoubleConsonant(stem) and the last letter is not 'l', 's' or 'z'
        // -> return stem without its last letter
        if (endsWithDoubleConsonant(stem) && "lsz".indexOf(stem.charAt(stem.length()-1)) == -1){
            return stem.substring(0, stem.length()-1);
        }
        // measure(stem) == 1 and endsWithCvc(stem) -> return stem + "e"
        if (measure(stem) == 1 && endsWithCvc(stem)){
            return (stem + "e");
        }
        return stem;
    }

    // stemming words ending with y
     String step1c(String word) {
        // if word ends with "y" and containsVowel(word without the final "y")
        // -> return the word with the final "y" replaced by "i"
        if (word.endsWith("y") && containsVowel(word.substring(0, word.length()-1))){
            return (word.substring(0, word.length()-1) + "i");
        }
        return word;
    }

    // helpers

    // true if the letter at position i is a consonant
    private boolean isConsonant(String word, int i) {
        char letter = word.charAt(i);
        if (VOWELS.indexOf(letter) >= 0) return false;
        // y -> position 0: consonant, otherwise: consonant only if the previous letter is not a consonant
        if (letter == 'y' && i == 0) return true;
        if (letter == 'y' && isConsonant(word, i-1)) return false;
        return true;
    }

    // true if the word has at least one vowel
    private boolean containsVowel(String word) {
        for (int i = 0; i < word.length(); i++) {
            if (!isConsonant(word, i)) return true;
        }
        return false;
    }

    // true if the word ends with two identical consonants
    private boolean endsWithDoubleConsonant(String word) {
        if (word.length() >= 2) {
            char lastChar = word.charAt(word.length()-1);
            char beforeLastChar = word.charAt(word.length()-2);
            if (lastChar == beforeLastChar && isConsonant(word, word.length()-1)){
                return true;
            }
        }
        return false;
    }

    // true if the word ends with consonant-vowel-consonant, last consonant not w, x or y
    private boolean endsWithCvc(String word) {
        if (word.length() >= 3) {
            char lastLetter = word.charAt(word.length()-1);
            if ("wxy".indexOf(lastLetter) == -1 &&
                    isConsonant(word, word.length() - 1) &&
                    !isConsonant(word, word.length() - 2) &&
                    isConsonant(word, word.length() - 3)
                    ) {
                return true;
            }
        }
        return false;
    }

    // measure m: number of vowel-then-consonant transitions in the word
    private int measure(String word) {
        int measure = 0;
        boolean prevLetterWasVowel = false;

        for (int i = 0; i < word.length(); i++) {
            if (prevLetterWasVowel && isConsonant(word, i)) measure++;
            prevLetterWasVowel = !isConsonant(word, i);
        }

        return measure;
    }

}
