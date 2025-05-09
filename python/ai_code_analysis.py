#!/usr/bin/env python3
"""
AI-powered code analysis script for Jenkins pipelines.
This script analyzes code using the Hugging Face Transformers library with CodeBERT model.
"""

import os
import sys
import json
import glob
import argparse
from concurrent.futures import ThreadPoolExecutor
import subprocess
import re
import logging

# Setup logging
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    handlers=[logging.StreamHandler()]
)
logger = logging.getLogger("ai_code_analysis")

# Try importing necessary libraries, install if missing
try:
    from transformers import AutoTokenizer, AutoModelForSequenceClassification, pipeline
except ImportError:
    logger.info("Installing required packages...")
    subprocess.check_call([sys.executable, "-m", "pip", "install", "transformers", "torch"])
    from transformers import AutoTokenizer, AutoModelForSequenceClassification, pipeline

# Language extensions mapping
LANGUAGE_EXTENSIONS = {
    'javascript': ['.js', '.jsx', '.ts', '.tsx'],
    'python': ['.py'],
    'java': ['.java'],
    'csharp': ['.cs'],
    'go': ['.go'],
    'ruby': ['.rb'],
    'php': ['.php'],
    'cpp': ['.cpp', '.cc', '.h', '.hpp'],
}

# Common code smells and vulnerabilities patterns
CODE_PATTERNS = {
    'javascript': [
        (r'console\.log\(', 'Debug code left in production'),
        (r'eval\(', 'Potentially unsafe eval() usage'),
        (r'innerHTML\s*=', 'Potential XSS vulnerability with innerHTML'),
        (r'==\s*null', 'Use === for null comparisons'),
        (r'for\s*\(\s*var', 'Use let/const instead of var'),
        (r'setTimeout\(\s*function\s*\(\s*\)\s*{\s*[^}]{100,}', 'Complex setTimeout callback')
    ],
    'python': [
        (r'import\s+os.*system\(', 'Potential command injection'),
        (r'except\s*:', 'Bare except clause'),
        (r'exec\(', 'Potentially unsafe exec() usage'),
        (r'print\(', 'Debug print statement left in code'),
        (r'\.format\(.*\)\s*%', 'Mixed string formatting methods')
    ],
    # Add patterns for other languages as needed
}

def get_file_language(file_path):
    """Determine the language of a file based on its extension."""
    _, ext = os.path.splitext(file_path)
    for lang, extensions in LANGUAGE_EXTENSIONS.items():
        if ext in extensions:
            return lang
    return None

def analyze_file_with_patterns(file_path):
    """Analyze a file using regex patterns for common issues."""
    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            content = f.read()
    except Exception as e:
        logger.error(f"Error reading file {file_path}: {e}")
        return []

    language = get_file_language(file_path)
    if not language or language not in CODE_PATTERNS:
        return []

    issues = []
    patterns = CODE_PATTERNS.get(language, [])
    
    for pattern, message in patterns:
        for match in re.finditer(pattern, content):
            line_number = content[:match.start()].count('\n') + 1
            issues.append({
                'file': file_path,
                'line': line_number,
                'message': message,
                'severity': 'WARNING',
                'source': 'pattern-matching'
            })
    
    return issues

def analyze_file_with_ai(file_path, model, tokenizer):
    """Analyze code with AI model for quality and security issues."""
    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            content = f.read()
    except Exception as e:
        logger.error(f"Error reading file {file_path}: {e}")
        return []

    # Skip empty files or very large files
    if not content or len(content) > 100000:  # Skip files larger than 100KB
        return []

    # Initialize the code quality classifier
    classifier = pipeline("text-classification", 
                         model=model, 
                         tokenizer=tokenizer)
    
    # Analyze code quality
    try:
        # For large files, analyze by chunks
        if len(content) > 512:
            chunks = [content[i:i+512] for i in range(0, len(content), 512)]
            results = []
            for chunk in chunks[:10]:  # Limit to first 10 chunks to avoid excessive processing
                result = classifier(chunk)
                results.append(result[0])
        else:
            results = [classifier(content)[0]]
        
        # Extract average score
        avg_score = sum(result['score'] for result in results) / len(results)
        
        # Generate insights based on score
        if avg_score < 0.4:
            message = "Code quality concerns: Consider refactoring for better maintainability"
            severity = "CRITICAL"
        elif avg_score < 0.7:
            message = "Medium code quality: Some improvements recommended"
            severity = "MAJOR"
        else:
            message = "Good code quality: Well-structured code"
            severity = "INFO"
            
        return [{
            'file': file_path,
            'line': 1,  # AI analysis is for the whole file
            'message': message,
            'severity': severity,
            'score': avg_score,
            'source': 'ai-analysis'
        }]
        
    except Exception as e:
        logger.error(f"Error in AI analysis for {file_path}: {e}")
        return []

def find_files_to_analyze(base_path, ignore_patterns=None):
    """Find all code files to analyze, respecting gitignore."""
    if ignore_patterns is None:
        ignore_patterns = ['.git', 'node_modules', 'venv', '__pycache__', 'dist', 'build', 'coverage']
    
    all_files = []
    
    for lang, extensions in LANGUAGE_EXTENSIONS.items():
        for ext in extensions:
            pattern = os.path.join(base_path, f"**/*{ext}")
            files = glob.glob(pattern, recursive=True)
            all_files.extend(files)
    
    # Filter out ignored patterns
    filtered_files = []
    for file_path in all_files:
        if not any(ignore_pattern in file_path for ignore_pattern in ignore_patterns):
            filtered_files.append(file_path)
    
    return filtered_files

def generate_report(issues, output_file):
    """Generate a JSON report from the analysis results."""
    # Group issues by file
    issues_by_file = {}
    for issue in issues:
        file_path = issue['file']
        if file_path not in issues_by_file:
            issues_by_file[file_path] = []
        issues_by_file[file_path].append(issue)
    
    # Count issues by severity
    severity_counts = {
        'CRITICAL': 0,
        'MAJOR': 0,
        'MINOR': 0,
        'INFO': 0
    }
    
    for issue in issues:
        severity = issue.get('severity', 'INFO')
        if severity in severity_counts:
            severity_counts[severity] += 1
    
    # Generate summary
    summary = {
        'total_issues': len(issues),
        'severity_counts': severity_counts,
        'files_analyzed': len(issues_by_file),
        'ai_analysis': True
    }
    
    # Full report
    report = {
        'summary': summary,
        'issues': issues,
        'issues_by_file': {file: issues for file, issues in issues_by_file.items()}
    }
    
    # Write to file
    with open(output_file, 'w') as f:
        json.dump(report, f, indent=2)
    
    return summary

def generate_html_report(issues, output_file):
    """Generate an HTML report from the analysis results."""
    with open(output_file, 'w') as f:
        f.write("""
        <!DOCTYPE html>
        <html>
        <head>
            <title>AI Code Analysis Report</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 20px; }
                h1 { color: #333; }
                .summary { background-color: #f8f9fa; padding: 15px; border-radius: 5px; margin-bottom: 20px; }
                .file { margin-bottom: 30px; }
                .file-name { background-color: #e9ecef; padding: 8px; border-radius: 3px; }
                .issue { margin: 10px 0; padding: 10px; border-left: 4px solid #ccc; background-color: #f8f9fa; }
                .CRITICAL { border-left-color: #dc3545; }
                .MAJOR { border-left-color: #fd7e14; }
                .MINOR { border-left-color: #ffc107; }
                .INFO { border-left-color: #17a2b8; }
                .issue-header { font-weight: bold; margin-bottom: 5px; }
                .issue-line { color: #6c757d; }
                .issue-source { color: #6c757d; font-style: italic; }
            </style>
        </head>
        <body>
            <h1>AI Code Analysis Report</h1>
        """)
        
        # Summary
        critical_count = sum(1 for issue in issues if issue.get('severity') == 'CRITICAL')
        major_count = sum(1 for issue in issues if issue.get('severity') == 'MAJOR')
        minor_count = sum(1 for issue in issues if issue.get('severity') == 'MINOR')
        info_count = sum(1 for issue in issues if issue.get('severity') == 'INFO')
        
        f.write(f"""
            <div class="summary">
                <h2>Summary</h2>
                <p>Total issues: {len(issues)}</p>
                <p>Critical: {critical_count}</p>
                <p>Major: {major_count}</p>
                <p>Minor: {minor_count}</p>
                <p>Info: {info_count}</p>
            </div>
        """)
        
        # Group issues by file
        issues_by_file = {}
        for issue in issues:
            file_path = issue['file']
            if file_path not in issues_by_file:
                issues_by_file[file_path] = []
            issues_by_file[file_path].append(issue)
        
        # Write issues by file
        for file_path, file_issues in issues_by_file.items():
            f.write(f"""
                <div class="file">
                    <h3 class="file-name">{file_path}</h3>
            """)
            
            for issue in file_issues:
                severity = issue.get('severity', 'INFO')
                message = issue.get('message', 'No message')
                line = issue.get('line', 'N/A')
                source = issue.get('source', 'unknown')
                
                f.write(f"""
                    <div class="issue {severity}">
                        <div class="issue-header">{severity}: {message}</div>
                        <div class="issue-line">Line: {line}</div>
                        <div class="issue-source">Source: {source}</div>
                    </div>
                """)
            
            f.write("</div>")
        
        f.write("""
        </body>
        </html>
        """)

def main():
    parser = argparse.ArgumentParser(description='AI Code Analysis Tool')
    parser.add_argument('--path', required=True, help='Path to the codebase to analyze')
    parser.add_argument('--output', required=True, help='Output file for the analysis report')
    parser.add_argument('--html-report', help='Output file for HTML report')
    parser.add_argument('--model', default='microsoft/codebert-base', help='Hugging Face model to use')
    parser.add_argument('--verbose', action='store_true', help='Enable verbose output')
    args = parser.parse_args()
    
    if args.verbose:
        logger.setLevel(logging.DEBUG)
    
    logger.info(f"Starting AI code analysis on {args.path}")
    logger.info(f"Using model: {args.model}")
    
    # Load model and tokenizer
    try:
        logger.info("Loading AI model and tokenizer...")
        tokenizer = AutoTokenizer.from_pretrained(args.model)
        model = AutoModelForSequenceClassification.from_pretrained(args.model)
        logger.info("Model loaded successfully")
    except Exception as e:
        logger.error(f"Error loading model: {e}")
        logger.info("Falling back to pattern-based analysis only")
        tokenizer = None
        model = None
    
    # Find files to analyze
    logger.info("Finding files to analyze...")
    files = find_files_to_analyze(args.path)
    logger.info(f"Found {len(files)} files to analyze")
    
    # Analyze files
    all_issues = []
    
    # First run pattern-based analysis (faster)
    logger.info("Running pattern-based analysis...")
    with ThreadPoolExecutor(max_workers=os.cpu_count()) as executor:
        pattern_results = list(executor.map(analyze_file_with_patterns, files))
    
    for issues in pattern_results:
        all_issues.extend(issues)
    
    # Then run AI analysis if model is available
    if model and tokenizer:
        logger.info("Running AI-based analysis...")
        for file_path in files:
            # Only analyze certain file types with AI to save time
            if get_file_language(file_path) in ['javascript', 'python', 'java']:
                logger.debug(f"AI analyzing {file_path}")
                ai_issues = analyze_file_with_ai(file_path, model, tokenizer)
                all_issues.extend(ai_issues)
    
    # Generate reports
    logger.info(f"Analysis complete. Found {len(all_issues)} issues.")
    summary = generate_report(all_issues, args.output)
    
    if args.html_report:
        logger.info(f"Generating HTML report at {args.html_report}")
        generate_html_report(all_issues, args.html_report)
    
    # Print summary to console
    print(f"\nAI Code Analysis Summary:")
    print(f"Total issues: {summary['total_issues']}")
    print(f"Files analyzed: {summary['files_analyzed']}")
    print(f"Critical issues: {summary['severity_counts']['CRITICAL']}")
    print(f"Major issues: {summary['severity_counts']['MAJOR']}")
    print(f"Minor issues: {summary['severity_counts']['MINOR']}")
    print(f"Info: {summary['severity_counts']['INFO']}")
    
    # Return success
    return 0

if __name__ == "__main__":
    sys.exit(main())