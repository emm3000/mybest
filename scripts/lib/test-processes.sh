write_stub lsof <<<'awk -F "\t" "{ print \"p\" \$1; print \"c\" \$2; print \"fcwd\"; print \"n\" \$3 }" ../processes'
write_stub ps <<<'if [[ $* == *ppid* ]]; then cat ../tree; else awk -F "\t" "{ print \$1, \$4 }" ../processes; fi'
write_stub kill <<'STUB'
echo "$1" >>../killed
awk -F '\t' -v pid="$1" '$1 != pid' ../processes >"../processes.$$" && mv "../processes.$$" ../processes
STUB
write_stub sleep <<<'exit 0'

GRADLE_DAEMON="java org.gradle.launcher.daemon.bootstrap.GradleDaemon 9.9.4"
KOTLIN_DAEMON="java org.jetbrains.kotlin.daemon.KotlinCompileDaemon"

add_process() {
  printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$PWD/$3" "${4:-$2}" >>processes
}
