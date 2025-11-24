#!/usr/bin/env python3
import sys
import os
from pathlib import Path

def strip_comments_from_java(src: str) -> str:
    i = 0
    n = len(src)
    out = []
    state = 'normal'
    while i < n:
        c = src[i]
        nxt = src[i+1] if i+1 < n else ''
        if state == 'line_comment':
            if c == '\n':
                out.append(c)
                state = 'normal'
            # else skip char
            i += 1
            continue
        if state == 'block_comment':
            if c == '*' and nxt == '/':
                i += 2
                state = 'normal'
            else:
                i += 1
            continue
        if state == 'double_quote':
            out.append(c)
            if c == '\\':
                if i+1 < n:
                    out.append(src[i+1])
                    i += 2
                    continue
            elif c == '"':
                state = 'normal'
            i += 1
            continue
        if state == 'single_quote':
            out.append(c)
            if c == '\\':
                if i+1 < n:
                    out.append(src[i+1])
                    i += 2
                    continue
            elif c == "'":
                state = 'normal'
            i += 1
            continue
        # normal state
        if c == '/' and nxt == '/':
            state = 'line_comment'
            i += 2
            continue
        if c == '/' and nxt == '*':
            state = 'block_comment'
            i += 2
            continue
        if c == '"':
            out.append(c)
            state = 'double_quote'
            i += 1
            continue
        if c == "'":
            out.append(c)
            state = 'single_quote'
            i += 1
            continue
        out.append(c)
        i += 1
    return ''.join(out)


def main():
    root = Path('src')
    if not root.exists():
        print('src directory not found', file=sys.stderr)
        sys.exit(2)
    changed = []
    for path in root.rglob('*.java'):
        p = path
        try:
            text = p.read_text(encoding='utf-8')
        except Exception as e:
            print('Failed to read', p, e)
            continue
        new = strip_comments_from_java(text)
        if new != text:
            p.write_text(new, encoding='utf-8')
            changed.append(str(p))
    print('Files changed:', len(changed))
    for f in changed:
        print(f)

if __name__ == '__main__':
    main()

