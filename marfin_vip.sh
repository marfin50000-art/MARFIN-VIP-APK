#!/system/bin/sh
# MARFIN VIP firewall controller
BLUE='\033[1;96m'; WHITE='\033[1;97m'; GREEN='\033[1;92m'; RED='\033[1;91m'; RESET='\033[0m'

show_rule_status() {
    label=$1; shift
    if iptables -C OUTPUT "$@" >/dev/null 2>&1; then
        printf "  ${GREEN}[ON ]${RESET} %s\n" "$label"
    else
        printf "  ${RED}[OFF]${RESET} %s\n" "$label"
    fi
}
show_status() {
    printf "\nMARFIN VIP - STATUS ATURAN\n"
    show_rule_status 'TCP keluar port 80 diblokir' -p tcp -m tcp --dport 80 -j DROP
    show_rule_status 'Tujuan 34.0.0.0/8 diblokir' -d 34.0.0.0/8 -j DROP
    show_rule_status 'Tujuan 35.0.0.0/8 diblokir' -d 35.0.0.0/8 -j DROP
    show_rule_status 'Tujuan 142.250.0.0/16 diblokir' -d 142.250.0.0/16 -j DROP
    show_rule_status 'Tujuan 172.217.0.0/16 diblokir' -d 172.217.0.0/16 -j DROP
    show_rule_status 'Tujuan 216.58.0.0/16 diblokir' -d 216.58.0.0/16 -j DROP
}
turn_on() {
    add_rule() {
        if ! iptables -C OUTPUT "$@" >/dev/null 2>&1; then
            iptables -A OUTPUT "$@" || return 1
        fi
    }
    add_rule -p tcp -m tcp --dport 80 -j DROP || return 1
    add_rule -d 34.0.0.0/8 -j DROP || return 1
    add_rule -d 35.0.0.0/8 -j DROP || return 1
    add_rule -d 142.250.0.0/16 -j DROP || return 1
    add_rule -d 172.217.0.0/16 -j DROP || return 1
    add_rule -d 216.58.0.0/16 -j DROP || return 1
    echo "MARFIN VIP: aturan blokir diaktifkan."
    show_status
}
turn_off() {
    while iptables -D OUTPUT -p tcp -m tcp --dport 80 -j DROP 2>/dev/null; do :; done
    while iptables -D OUTPUT -d 34.0.0.0/8 -j DROP 2>/dev/null; do :; done
    while iptables -D OUTPUT -d 35.0.0.0/8 -j DROP 2>/dev/null; do :; done
    while iptables -D OUTPUT -d 142.250.0.0/16 -j DROP 2>/dev/null; do :; done
    while iptables -D OUTPUT -d 172.217.0.0/16 -j DROP 2>/dev/null; do :; done
    while iptables -D OUTPUT -d 216.58.0.0/16 -j DROP 2>/dev/null; do :; done
    echo "MARFIN VIP: aturan blokir yang cocok telah dihapus."
    show_status
}
case "${1:-menu}" in
  on) turn_on ;;
  off) turn_off ;;
  status) show_status ;;
  *) echo "Gunakan perintah: on | off | status" ;;
esac
