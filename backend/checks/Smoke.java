import com.careerpilot.util.*;
import java.util.Arrays;

public class Smoke {
    public static void main(String[] args) {
        String[] words = new String[568];
        Arrays.fill(words, "Java");
        var chunks = WordChunks.split(words, 200, 40);
        assert chunks.size() == 4;
        assert chunks.get(1).startWord() == 161;
        assert chunks.getLast().wordCount() == 88;
        assert chunks.getLast().endWord() == 568;
        assert WordChunks.split(Arrays.copyOf(words,200),200,40).size() == 1;
        try {
            WordChunks.split(words, 200, 200);
            throw new AssertionError("Overlap must be smaller than size");
        } catch (IllegalArgumentException expected) {}
        var a = new float[]{1,0};
        assert VectorUtils.cosineSimilarity(a,a) == 1;
        assert VectorUtils.cosineSimilarity(a,new float[]{0,1}) == 0;
        assert VectorUtils.cosineSimilarity(a,new float[]{-1,0}) == -1;
        try {
            VectorUtils.cosineSimilarity(a,new float[]{1});
            throw new AssertionError("Mismatched dimensions");
        } catch (IllegalArgumentException expected) {}
        System.out.println("10 checks passed");
    }
}
