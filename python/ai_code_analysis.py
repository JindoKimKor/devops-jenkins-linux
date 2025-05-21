#!/usr/bin/env python3
"""
AI-powered code analysis script for Jenkins pipelines.
This script analyzes code using pattern matching and optionally the Hugging Face Transformers library.
"""

import os
import sys
import glob
import argparse
import json
from concurrent.futures import ThreadPoolExecutor
import subprocess
import re
import logging
import pkg_resources

# Setup logging
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    handlers=[logging.StreamHandler()]
)
logger = logging.getLogger("ai_code_analysis")

# Automatically install required packages if missing
required_packages = ['transformers', 'torch', 'tensorflow']
installed_packages = {pkg.key for pkg in pkg_resources.working_set}

for package in required_packages:
    if package not in installed_packages:
        logger.info(f"Installing required package: {package}")
        subprocess.check_call([sys.executable, '-m', 'pip', 'install', package])

# Try importing necessary libraries after ensuring installation
try:
    import torch
    from transformers import AutoTokenizer, AutoModelForSequenceClassification, pipeline
    has_transformers = True
    logger.info("Successfully loaded transformers library")
    logger.info(f"Using torch version: {torch.__version__}")
except ImportError as e:
    logger.error(f"Error importing transformers: {e}")
    logger.info("Running with pattern-based analysis only.")
    has_transformers = False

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
        logger.debug(f"Skipping {file_path}: Empty or too large")
        return []

    logger.debug(f"Creating classifier pipeline for {file_path}")
    # Initialize the code quality classifier with device placement
    try:
        # Check if GPU is available and use it if possible
        device = 0 if torch.cuda.is_available() else -1
        logger.debug(f"Using device: {'GPU' if device == 0 else 'CPU'}")
        
        classifier = pipeline(
            "text-classification", 
            model=model, 
            tokenizer=tokenizer,
            device=device
        )
        logger.debug("Pipeline created successfully")
    except Exception as e:
        logger.error(f"Error creating pipeline: {e}")
        return []
    
    # Analyze code quality
    try:
        logger.debug(f"Starting analysis of {file_path}")
        # For large files, analyze by chunks
        if len(content) > 512:
            chunks = [content[i:i+512] for i in range(0, len(content), 512)]
            results = []
            for i, chunk in enumerate(chunks[:10]):  # Limit to first 10 chunks
                logger.debug(f"Analyzing chunk {i+1}/{min(10, len(chunks))}")
                result = classifier(chunk)
                results.append(result[0])
                logger.debug(f"Chunk score: {result[0]['score']}")
        else:
            logger.debug("Analyzing whole file at once")
            results = [classifier(content)[0]]
            logger.debug(f"File score: {results[0]['score']}")
        
        # Extract average score
        avg_score = sum(result['score'] for result in results) / len(results)
        logger.debug(f"Average score: {avg_score}")
        
        # Basic code quality analysis based on score
        if avg_score < 0.4:
            message = "Code quality concerns: Consider refactoring for better maintainability"
            severity = "CRITICAL"
        elif avg_score < 0.7:
            message = "Medium code quality: Some improvements recommended"
            severity = "MAJOR"
        else:
            message = "Good code quality: Well-structured code"
            severity = "INFO"
        
        # Analyze code patterns for common issues
        common_issues = []
        if "try" in content and "except:" in content and "Exception" not in content:
            common_issues.append("Bare except clause detected")
        
        if content.count("TODO") > 0:
            common_issues.append(f"Found {content.count('TODO')} TODO comments")
        
        # Include common issues in the analysis
        if common_issues:
            message += f" - Issues: {', '.join(common_issues)}"
        
        logger.debug(f"AI analysis complete for {file_path}")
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
        logger.error(f"Exception details: {str(e)}")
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

def print_analysis_results(issues):
    """Print analysis results directly to console."""
    # Count issues by severity
    severity_counts = {
        'CRITICAL': 0,
        'MAJOR': 0,
        'MINOR': 0,
        'INFO': 0,
        'WARNING': 0
    }
    
    for issue in issues:
        severity = issue.get('severity', 'INFO')
        if severity in severity_counts:
            severity_counts[severity] += 1
    
    # Group issues by file
    issues_by_file = {}
    for issue in issues:
        file_path = issue['file']
        if file_path not in issues_by_file:
            issues_by_file[file_path] = []
        issues_by_file[file_path].append(issue)
    
    # Print summary
    print("\n===== AI CODE ANALYSIS SUMMARY =====")
    print(f"Total issues found: {len(issues)}")
    print(f"Files analyzed: {len(issues_by_file)}")
    print(f"Critical issues: {severity_counts['CRITICAL']}")
    print(f"Major issues: {severity_counts['MAJOR']}")
    print(f"Warnings: {severity_counts['WARNING']}")
    print(f"Minor issues: {severity_counts['MINOR']}")
    print(f"Info: {severity_counts['INFO']}")
    
    # Print detailed issues by file
    print("\n===== DETAILED ANALYSIS =====")
    for file_path, file_issues in issues_by_file.items():
        print(f"\nFile: {file_path}")
        for issue in file_issues:
            severity = issue.get('severity', 'INFO')
            message = issue.get('message', 'No message')
            line = issue.get('line', 'N/A')
            source = issue.get('source', 'unknown')
            
            print(f"  [{severity}] Line {line}: {message} ({source})")
    
    print("\n===== END OF ANALYSIS =====")

def generate_json_report(issues):
    """Generate a JSON report from the analysis results."""
    # Count issues by severity
    severity_counts = {
        'CRITICAL': 0,
        'MAJOR': 0,
        'MINOR': 0,
        'INFO': 0,
        'WARNING': 0
    }
    
    for issue in issues:
        severity = issue.get('severity', 'INFO')
        if severity in severity_counts:
            severity_counts[severity] += 1
    
    # Group issues by file
    issues_by_file = {}
    for issue in issues:
        file_path = issue['file']
        if file_path not in issues_by_file:
            issues_by_file[file_path] = []
        issues_by_file[file_path].append(issue)
    
    # Create the report object
    report = {
        'summary': {
            'total_issues': len(issues),
            'files_analyzed': len(issues_by_file),
            'severity_counts': severity_counts
        },
        'issues_by_file': {}
    }
    
    # Add detailed issues by file
    for file_path, file_issues in issues_by_file.items():
        report['issues_by_file'][file_path] = []
        for issue in file_issues:
            report['issues_by_file'][file_path].append({
                'severity': issue.get('severity', 'INFO'),
                'message': issue.get('message', 'No message'),
                'line': issue.get('line', 'N/A'),
                'source': issue.get('source', 'unknown')
            })
    
    return report

def save_json_report(report, output_path):
    """Save the JSON report to a file."""
    try:
        with open(output_path, 'w', encoding='utf-8') as f:
            json.dump(report, f, indent=2)
        logger.info(f"JSON report saved to {output_path}")
        return True
    except Exception as e:
        logger.error(f"Error saving JSON report: {e}")
        return False

def main():
    parser = argparse.ArgumentParser(description='AI Code Analysis Tool')
    parser.add_argument('--path', required=True, help='Path to the codebase to analyze')
    parser.add_argument('--model', default='distilbert-base-uncased', help='Hugging Face model to use')
    parser.add_argument('--verbose', action='store_true', help='Enable verbose output')
    parser.add_argument('--report', default='report.json', help='Path to save JSON report')
    parser.add_argument('--ai-only', action='store_true', help='Run only AI analysis')
    parser.add_argument('--patterns-only', action='store_true', help='Run only pattern-based analysis')
    args = parser.parse_args()
    
    if args.verbose:
        logger.setLevel(logging.DEBUG)
    
    logger.info(f"Starting AI code analysis on {args.path}")
    logger.info(f"Using model: {args.model}")
    
    # # Create requirements file if needed
    # create_requirements_file()
    
    # Load model and tokenizer if transformers is available
    model = None
    tokenizer = None
    if has_transformers and not args.patterns_only:
        try:
            logger.info("Loading AI model and tokenizer...")
            # Use a smaller, classification-ready model by default
            model_name = args.model
            logger.info(f"Using model: {model_name}")
            
            tokenizer = AutoTokenizer.from_pretrained(model_name)
            model = AutoModelForSequenceClassification.from_pretrained(model_name)
            
            logger.info("Model loaded successfully")
            if torch.cuda.is_available():
                logger.info("CUDA available, will use GPU acceleration")
                model = model.to('cuda')
            else:
                logger.info("CUDA not available, using CPU")
        except Exception as e:
            logger.error(f"Error loading model: {e}")
            logger.error(f"Detailed error: {str(e)}")
            logger.info("Falling back to pattern-based analysis only")
            model = None
            tokenizer = None
    elif args.patterns_only:
        logger.info("Running with pattern-based analysis only (--patterns-only flag)")
    else:
        logger.info("Transformers library not available. Running with pattern-based analysis only.")
    
    # Find files to analyze
    logger.info("Finding files to analyze...")
    files = find_files_to_analyze(args.path)
    logger.info(f"Found {len(files)} files to analyze")
    
    # Analyze files
    all_issues = []
    
    # Run pattern-based analysis if not explicitly disabled
    if not args.ai_only:
        logger.info("Running pattern-based analysis...")
        with ThreadPoolExecutor(max_workers=os.cpu_count()) as executor:
            pattern_results = list(executor.map(analyze_file_with_patterns, files))
        
        for issues in pattern_results:
            all_issues.extend(issues)
    
    # Run AI analysis if model and tokenizer are available
    if model and tokenizer:
        logger.info("Running AI-based analysis...")
        analyzed_count = 0
        for file_path in files:
            # Only analyze certain file types with AI to save time
            if get_file_language(file_path) in ['javascript', 'python', 'java']:
                logger.debug(f"AI analyzing {file_path}")
                ai_issues = analyze_file_with_ai(file_path, model, tokenizer)
                all_issues.extend(ai_issues)
                analyzed_count += 1
                if analyzed_count % 10 == 0:
                    logger.info(f"AI analyzed {analyzed_count} files so far")
        logger.info(f"AI analysis completed for {analyzed_count} files")
    elif args.ai_only:
        logger.error("AI analysis was requested but transformers library or model loading failed")
    
    # Display results directly in console
    logger.info(f"Analysis complete. Found {len(all_issues)} issues.")
    print_analysis_results(all_issues)
    
    # Generate and save JSON report
    report = generate_json_report(all_issues)
    report_path = args.report
    # Ensure the report is saved in the workspace root
    if not os.path.isabs(report_path):
        workspace = os.environ.get('WORKSPACE', os.getcwd())
        report_path = os.path.join(workspace, report_path)
    
    logger.info(f"Saving JSON report to {report_path}")
    save_json_report(report, report_path)
    
    # Return success
    return 0

if __name__ == "__main__":
    sys.exit(main())