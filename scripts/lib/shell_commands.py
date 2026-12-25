import json
import os
import re
import sys

HEREDOC = re.compile(r"(?<!<)<<-?[ \t]*(['\"]?)(\w+)\1([^\n]*)\n(?:.*?\n)??[ \t]*\2[ \t]*(?=\n|$)", re.S)
REDIRECT = re.compile(r"\d*(?:&>>?|[<>]{1,3}[&|]?)")
SHELLS = {"bash", "sh", "zsh"}
GIT_OPTIONS_WITH_VALUE = {"-C", "-c", "--git-dir", "--work-tree", "--namespace"}


def run_hook(refusal):
    try:
        call = json.load(sys.stdin)
        reason = refusal(call["tool_input"]["command"], call.get("cwd") or os.getcwd())
    except Exception as error:
        reason = f"the check itself failed: {error!r}"
    if reason:
        print(f"Blocked by {os.path.basename(sys.argv[0])}: {reason}", file=sys.stderr)
        sys.exit(2)


def located_commands(script, folder):
    for words in split_commands(HEREDOC.sub(r"\3\n", script)):
        if words[0] == "cd":
            folder = resolve(folder, words[-1] if len(words) > 1 else "~")
        else:
            yield folder, words


def resolve(folder, path):
    path = os.path.expanduser(os.path.expandvars(path))
    if "$" in path or path == "-":
        return None
    if os.path.isabs(path):
        return path
    return folder and os.path.join(folder, path)


def program_arguments(words, program):
    names = [os.path.basename(word) for word in words]
    return words[names.index(program) + 1:] if program in names else None


def git_call(words):
    arguments = program_arguments(words, "git")
    if arguments is None:
        return None
    options = []
    while arguments and arguments[0].startswith("-"):
        size = 2 if arguments[0] in GIT_OPTIONS_WITH_VALUE else 1
        options += arguments[:size]
        arguments = arguments[size:]
    return options, arguments[0] if arguments else "", arguments[1:]


def split_commands(script):
    found = []
    for words in scan(script):
        found.append(words)
        if SHELLS & {os.path.basename(word) for word in words}:
            for flag, argument in zip(words, words[1:]):
                if re.fullmatch(r"-\w*c", flag):
                    found += split_commands(argument)
    return found


def scan(script):
    found, words, word = [], [], None
    is_redirect_target = False
    position = 0

    def end_word():
        nonlocal word, is_redirect_target
        if word is not None:
            if not is_redirect_target:
                words.append(word)
            is_redirect_target = False
        word = None

    def end_command():
        nonlocal words, is_redirect_target
        end_word()
        is_redirect_target = False
        if words:
            found.append(words)
        words = []

    while position < len(script):
        character = script[position]
        redirect = REDIRECT.match(script, position) if word is None or character in "<>&" else None
        if redirect:
            end_word()
            is_redirect_target = True
            position = redirect.end()
        elif character == "\\":
            escaped = script[position + 1:position + 2]
            if escaped != "\n":
                word = (word or "") + escaped
            position += 2
        elif character == "'":
            end = script.find("'", position + 1)
            end = len(script) if end < 0 else end
            word = (word or "") + script[position + 1:end]
            position = end + 1
        elif character == '"':
            text, nested, position = scan_double_quotes(script, position + 1)
            word = (word or "") + text
            found += nested
        elif character == "#" and word is None:
            end = script.find("\n", position)
            position = len(script) if end < 0 else end
        elif character == "`":
            word = (word or "") + "$"
            end_command()
            position += 1
        elif character in ";&|()\n":
            end_command()
            position += 1
        elif character.isspace():
            end_word()
            position += 1
        else:
            word = (word or "") + character
            position += 1
    end_command()
    return found


def scan_double_quotes(script, position):
    text, nested = "", []
    while position < len(script) and script[position] != '"':
        if script[position] == "\\":
            text += script[position + 1:position + 2]
            position += 2
        elif script.startswith("$(", position):
            end = closing_parenthesis(script, position + 2)
            nested += split_commands(script[position + 2:end])
            text += "$"
            position = end + 1
        else:
            text += script[position]
            position += 1
    return text, nested, position + 1


def closing_parenthesis(script, position):
    depth = 1
    while position < len(script):
        depth += {"(": 1, ")": -1}.get(script[position], 0)
        if depth == 0:
            break
        position += 1
    return position
