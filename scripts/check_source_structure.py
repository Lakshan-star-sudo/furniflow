"""Verify Java source package alignment and common architecture mistakes.
Run: python scripts/check_source_structure.py
"""
from pathlib import Path
import re, sys
root=Path(__file__).resolve().parents[1]/'src/main/java'
problems=[]; counts={}
for path in root.rglob('*.java'):
    text=path.read_text(encoding='utf-8-sig')
    match=re.search(r'^\s*package\s+([\w.]+)\s*;',text,re.M)
    expected='.'.join(path.relative_to(root).with_suffix('').parts[:-1])
    if not match or match.group(1)!=expected:
        problems.append(f'{path}: declared {match.group(1) if match else "missing"}, expected {expected}')
    name=path.name
    folder=path.parent.name
    counts[folder]=counts.get(folder,0)+1
    if name.endswith('Repository.java') and folder!='repository':
        problems.append(f'Misplaced repository: {path}')
    if name.endswith('Controller.java') and folder!='controller':
        problems.append(f'Misplaced controller: {path}')
    if name.endswith('ServiceImpl.java') and folder!='service':
        problems.append(f'Misplaced service: {path}')
print('Source files by package:', ', '.join(f'{k}: {v}' for k,v in sorted(counts.items())))
if problems:
    print('\n'.join(problems));sys.exit(1)
print('PASS: Java package declarations match folders; controllers, repositories and services are correctly placed.')
