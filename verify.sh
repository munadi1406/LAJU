#!/usr/bin/env bash
set -euo pipefail
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" Check.java Test*.java src/main/java/id/munadi/laju/{Captions,Transfer,Fast,Smart,Shield,QueueRules,Catalog,Streams,AdList,Navigator,Savings,Window,BrowserPolicy,BrowserWorkspace,DnsPolicy,MediaPolicy,SafeNames,VaultFormat,SessionTransfer}.java
for t in TestBrowserWorkspace TestAuditRepair TestMediaPolicy TestDnsPolicy TestBrowserPolicy TestCaptions TestNavigator TestSavings TestEighteen TestTen TestSix TestSmart Check TestFast; do
 java -cp "$out" id.munadi.laju."$t" "$@"
done

