package com.readtome.app.service;

import java.util.ArrayList;
import java.util.List;

final class WindowStitch {
    static final class Block {
        final String text;
        final int top;

        Block(String text, int top) {
            this.text = text;
            this.top = top;
        }
    }

    enum Advance { APPENDED, UNCHANGED, GAP, AMBIGUOUS }

    private final List<String> paragraphs = new ArrayList<>();
    private List<Block> previous;

    WindowStitch(List<Block> initial) {
        previous = new ArrayList<>(initial);
        for (Block block : initial) paragraphs.add(block.text);
    }

    List<String> paragraphs() {
        return new ArrayList<>(paragraphs);
    }

    boolean isAtPreviousViewport(List<Block> current, int tolerance) {
        if (current.size() != previous.size() || current.isEmpty()) return false;
        for (int i = 0; i < current.size(); i++) {
            Block expected = previous.get(i);
            Block actual = current.get(i);
            if (!expected.text.equals(actual.text) || Math.abs(expected.top - actual.top) > tolerance) return false;
        }
        return true;
    }

    Advance accept(List<Block> next, int scrollDelta, int tolerance) {
        List<Integer> matches = new ArrayList<>();
        List<Integer> located = new ArrayList<>();
        for (int length = 1; length <= Math.min(previous.size(), next.size()); length++) {
            boolean equal = true;
            boolean positionAgrees = false;
            for (int i = 0; i < length; i++) {
                Block old = previous.get(previous.size() - length + i);
                Block current = next.get(i);
                equal &= old.text.equals(current.text);
                positionAgrees |= Math.abs(old.top - current.top - scrollDelta) <= tolerance;
            }
            if (equal) {
                matches.add(length);
                if (scrollDelta > 0 && positionAgrees) located.add(length);
            }
        }
        if (matches.isEmpty()) return Advance.GAP;
        List<Integer> candidates = located.isEmpty() ? matches : located;
        if (candidates.size() != 1) return Advance.AMBIGUOUS;
        int overlap = candidates.get(0);
        if (overlap == next.size() && overlap == previous.size() && scrollDelta > 0 && located.isEmpty()) {
            return Advance.AMBIGUOUS;
        }
        previous = new ArrayList<>(next);
        if (overlap == next.size()) return Advance.UNCHANGED;
        for (int i = overlap; i < next.size(); i++) paragraphs.add(next.get(i).text);
        return Advance.APPENDED;
    }
}
