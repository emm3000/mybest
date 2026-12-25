session_processes() {
  local daemons
  daemons=$(ps -axww -o pid=,command= | awk '
    /org\.gradle\.launcher\.daemon\.bootstrap\.GradleDaemon|org\.jetbrains\.kotlin\.daemon\.KotlinCompileDaemon/ { printf " %s ", $1 }')
  { lsof -d cwd -Fpcn +c 0 2>/dev/null || true; } | awk -v daemons="$daemons" '
    /^p/ { pid = substr($0, 2) }
    /^c/ { name = substr($0, 2) }
    /^n/ && name != "netsimd" && name != "adb" && !index(daemons, " " pid " ") {
      print pid "\t" name "\t" substr($0, 2)
    }'
}

inside() {
  awk -F '\t' -v folder="$1" '$3 == folder || index($3, folder "/") == 1 { print $1 "\t" $2 }'
}
