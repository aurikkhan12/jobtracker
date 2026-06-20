package com.jobtracker.resume;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phase 5 - compares a resume against a job description using plain string processing.
 *
 * The approach: pull distinct, meaningful words out of the job description, then check which ones
 * also appear in the resume. The words that do not are the gaps worth addressing. No AI is
 * involved here - that is an optional layer on top (see {@link ClaudeResumeAdvisor}).
 */
@Service
public class ResumeMatcherService {

    /** Extremely common words that carry no signal as "keywords". */
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "you", "with", "are", "our", "this", "that", "will", "have", "from",
            "your", "their", "into", "they", "what", "when", "were", "been", "has", "had", "was", "who",
            "all", "any", "can", "may", "not", "but", "out", "use", "using", "used", "per", "via", "etc",
            "job", "role", "team", "work", "working", "ability", "experience", "years", "year", "month",
            "strong", "excellent", "good", "plus", "including", "include", "required", "preferred",
            "responsibilities", "requirements", "qualifications", "candidate", "candidates", "skills",
            "must", "should", "would", "about", "across", "within", "while", "also", "such", "than", "then",
            "looking", "seeking", "join", "want", "need", "help", "make", "build", "well", "able", "like");

    /** A token starts with a letter and may contain letters plus the symbols common in tech terms. */
    private static final Pattern TOKEN = Pattern.compile("[a-zA-Z][a-zA-Z+#.]*");

    public KeywordMatchResult match(String jobDescription, String resume) {
        Set<String> jobKeywords = extractKeywords(jobDescription);
        Set<String> resumeTokens = tokenize(resume);

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String keyword : jobKeywords) {
            if (resumeTokens.contains(keyword)) {
                matched.add(keyword);
            } else {
                missing.add(keyword);
            }
        }
        Collections.sort(matched);
        Collections.sort(missing);

        int total = jobKeywords.size();
        double percentage = total == 0 ? 0.0 : (matched.size() * 100.0) / total;
        double rounded = Math.round(percentage * 10.0) / 10.0;

        return new KeywordMatchResult(total, matched.size(), rounded, matched, missing, null);
    }

    /** Distinct, meaningful keywords from a job description. */
    Set<String> extractKeywords(String text) {
        Set<String> keywords = new TreeSet<>();
        for (String token : tokenize(text)) {
            if (token.length() >= 3 && !STOP_WORDS.contains(token)) {
                keywords.add(token);
            }
        }
        return keywords;
    }

    private Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<>();
        if (text == null) {
            return tokens;
        }
        Matcher matcher = TOKEN.matcher(text.toLowerCase());
        while (matcher.find()) {
            String token = trimTrailingDots(matcher.group());
            if (!token.isBlank()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    /** Keeps "c++", "c#", "node.js" intact but drops trailing dots from sentence punctuation. */
    private String trimTrailingDots(String token) {
        int end = token.length();
        while (end > 0 && token.charAt(end - 1) == '.') {
            end--;
        }
        return token.substring(0, end);
    }
}
