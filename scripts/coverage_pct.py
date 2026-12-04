#!/usr/bin/env python3
"""Print the JaCoCo line-coverage percentage (one decimal) from the XML report."""
import sys
import xml.etree.ElementTree as ET

root = ET.parse(sys.argv[1] if len(sys.argv) > 1 else "build/reports/jacoco/test/jacocoTestReport.xml").getroot()
c = next(x for x in root.findall("counter") if x.get("type") == "LINE")
missed, covered = int(c.get("missed")), int(c.get("covered"))
print(f"{100 * covered / (missed + covered):.1f}")
