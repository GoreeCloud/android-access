"""Bounded compiled JVM contract for the pinned Android/Compose toolchain.

Not a DEX audit or evidence of OS/IME compliance. Fail closed on a compiler
shape change; review the new implementation before updating the contract.
"""
import argparse
import pathlib
import re
import subprocess

PREFIX = "com.goreecloud.androidaccess."

def instructions(section):
    return [(int(m[1]), m[2], m[3].strip())
            for m in re.finditer(r"(?m)^[ \t]*(\d+):[ \t]+(\w+)[ \t]*(.*)$", section)]

def require(condition, reason):
    if not condition:
        raise ValueError(reason)

def verify(main, support):
    match = re.search(r"(?ms)^  protected void onCreate\(android\.os\.Bundle\);\n(.*?)(?=^  \S|\Z)", main)
    require(match is not None, "Missing Activity onCreate")
    code = instructions(match[1])
    hits = [i for i, (_, op, arg) in enumerate(code)
            if op == "invokevirtual" and "Method setRecentsScreenshotEnabled:(Z)V" in arg]
    require(len(hits) == 1, "Expected exactly one Recents request in onCreate")
    i = hits[0]
    require(i >= 5, "Missing SDK guard")
    guard = code[i-5:i]
    require([x[1] for x in guard] == ["getstatic","bipush","if_icmplt","aload_0","iconst_0"],
            "Unexpected SDK guard or non-false argument")
    require("android/os/Build$VERSION.SDK_INT:I" in guard[0][2] and guard[1][2] == "33",
            "Expected API 33 guard")
    require(i+1 < len(code) and guard[2][2] == str(code[i+1][0]),
            "Older API must skip the Recents call")
    content = [offset for offset, op, arg in code if op == "invokestatic" and "ComponentActivityKt.setContent" in arg]
    require(len(content) == 1 and code[i][0] < content[0], "Recents request must precede content")
    applied = [offset for offset, op, arg in code if op.startswith("invoke") and "Method applyScreenPrivacy:" in arg]
    require(len(applied) == 1 and code[i][0] < applied[0] < content[0], "Screenshot choice must be applied before content")
    # Kotlin's pinned default-argument constructor explicitly boxes false at
    # parameter index 1. Mask 125 leaves that Boolean argument non-defaulted.
    static = re.search(r"(?ms)^  static \{\};\n(.*?)(?=^  \S|^\}|\Z)", support)
    require(static is not None, "Missing report keyboard initializer")
    init = instructions(static[1])
    require([op for _,op,_ in init] == [
        "new","dup","iconst_0","iconst_0","invokestatic","iconst_0","iconst_0",
        "aconst_null","aconst_null","aconst_null","bipush","aconst_null",
        "invokespecial","putstatic","return"], "Unexpected keyboard initialization shape")
    require("class androidx/compose/foundation/text/KeyboardOptions" in init[0][2] and
            "Boolean.valueOf:(Z)Ljava/lang/Boolean;" in init[4][2] and init[10][2] == "125" and
            'KeyboardOptions."<init>":(ILjava/lang/Boolean;IILandroidx/compose/ui/text/input/PlatformImeOptions;Ljava/lang/Boolean;Landroidx/compose/ui/text/intl/LocaleList;ILkotlin/jvm/internal/DefaultConstructorMarker;)V' in init[12][2] and
            "Field ReportKeyboardOptions:Landroidx/compose/foundation/text/KeyboardOptions;" in init[13][2],
            "Expected explicit false auto-correction option")
    # One shared field with the option, no other text field, and four questions that use it.
    uses = [op for _,op,arg in instructions(support)
            if (op == "getstatic" and "Field ReportKeyboardOptions:" in arg)
            or (op.startswith("invoke") and re.search(r"TextField(Kt)?\.\w*TextField\b", arg))]
    require(uses == ["getstatic","invokestatic"], "Expected one report field using the shared options")
    questions = 0
    for method in re.split(r"(?m)^(?=  \S.*\);$)", support):
        # The field also calls itself again when Compose redraws it.
        if not re.search(r" ReportField\b", method.split("\n", 1)[0]):
            questions += sum(op == "invokestatic" and re.search(r"Method ReportField:", arg) is not None for _,op,arg in instructions(method))
    require(questions == 4, "Expected four report questions")

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("classes", type=pathlib.Path)
    p.add_argument("--javap", default="javap")
    a = p.parse_args()
    def dump(name):
        return subprocess.check_output([a.javap, "-c", "-p", "-classpath", str(a.classes), PREFIX+name],
                                       text=True, timeout=30)
    verify(dump("MainActivity"), dump("SupportScreenKt"))
    print("Compiled privacy contract passed: API 33 guard, false Recents request and screenshot choice before content, one report field with its keyboard option for four questions")

if __name__ == "__main__":
    main()
