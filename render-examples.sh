#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cli_jar="${repo_root}/grrrrreat-cli/target/grrrrreat-cli-0.1.0-SNAPSHOT.jar"
output_dir="${repo_root}/docs"
force_build=false

while [[ $# -gt 0 ]]; do
  case "$1" in
    --build)
      force_build=true
      shift
      ;;
    --out)
      output_dir="$2"
      shift 2
      ;;
    *)
      echo "Unknown option: $1" >&2
      echo "Usage: $0 [--build] [--out <dir>]" >&2
      exit 1
      ;;
  esac
done

if [[ "${force_build}" == true || ! -f "${cli_jar}" ]]; then
  echo "Building grrrrreat-cli..."
  mvn -f "${repo_root}/pom.xml" -q -pl grrrrreat-cli -am package -DskipTests
fi

mkdir -p "${output_dir}"

java -jar "${cli_jar}" validate \
  "${repo_root}/examples/commerce/views.grr" \
  "${repo_root}/examples/orders-flow/orders.grr"

java -jar "${cli_jar}" render \
  "${repo_root}/examples/commerce/views.grr" \
  --out "${output_dir}/commerce.html"

java -jar "${cli_jar}" render \
  "${repo_root}/examples/orders-flow/orders.grr" \
  --out "${output_dir}/orders-flow.html"
