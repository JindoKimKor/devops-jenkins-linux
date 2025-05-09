#!/usr/bin/env groovy

/**
 * Helper methods for AI code analysis
 */

def setupAiEnvironment(String workspaceDir) {
    echo "Setting up AI analysis environment..."
    
    // Check if Python is installed and install dependencies
    sh """
        python --version || { echo "Python not found"; exit 1; }
        
        # Create virtual environment if it doesn't exist
        if [ ! -d "${workspaceDir}/ai_env" ]; then
            python -m venv "${workspaceDir}/ai_env"
        fi
        
        # Activate virtual environment and install dependencies
        . "${workspaceDir}/ai_env/bin/activate"
        pip install --upgrade pip
        pip install -r "${workspaceDir}/ai_analysis_requirements.txt"
        deactivate
    """
    
    echo "AI environment setup complete"
    return true
}

def runAiAnalysis(String projectDir, String reportDir) {
    echo "Running AI code analysis..."
    
    // Create report directory if it doesn't exist
    sh "mkdir -p ${reportDir}/ai_analysis"
    
    // Run the analysis script
    def result = sh(
        script: """
            . "${env.WORKSPACE}/ai_env/bin/activate"
            python "${env.WORKSPACE}/ai_code_analysis.py" \
                --path "${projectDir}" \
                --output "${reportDir}/ai_analysis/report.json" \
                --html-report "${reportDir}/ai_analysis/report.html" \
                --verbose
            deactivate
        """,
        returnStatus: true
    )
    
    echo "AI code analysis completed with status: ${result}"
    return [
        status: result,
        reportPath: "${reportDir}/ai_analysis/report.json",
        htmlReportPath: "${reportDir}/ai_analysis/report.html"
    ]
}

def checkAiQualityGate(String reportPath) {
    echo "Checking AI analysis quality gate..."
    
    // Parse the analysis report
    def reportContent = readFile(reportPath)
    def report = readJSON text: reportContent
    
    // Extract the number of critical and major issues
    def criticalIssues = report.summary.severity_counts.CRITICAL ?: 0
    def majorIssues = report.summary.severity_counts.MAJOR ?: 0
    
    echo "Found ${criticalIssues} critical issues and ${majorIssues} major issues"
    
    // Define quality gate thresholds
    def criticalThreshold = 5  // Max allowed critical issues
    def majorThreshold = 20    // Max allowed major issues
    
    // Check if quality gate passes
    def passed = (criticalIssues <= criticalThreshold && majorIssues <= majorThreshold)
    
    return [
        passed: passed,
        criticalIssues: criticalIssues,
        majorIssues: majorIssues,
        criticalThreshold: criticalThreshold,
        majorThreshold: majorThreshold
    ]
}

def publishAiAnalysisReport(String htmlReportPath, String projectName) {
    echo "Publishing AI analysis report..."
    
    // Copy the HTML report to a location that can be served by Jenkins
    sh "cp ${htmlReportPath} ${env.WORKSPACE}/PRJob/${env.PR_BRANCH}/ai_analysis_report.html"
    
    // You may need to add custom code here to publish the report to your web server
    // or integrate with your existing reporting system
    
    echo "AI analysis report published"
    return true
}

return this