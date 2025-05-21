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
    
    // Run the analysis script without generating reports
    def result = sh(
        script: """
            . "${env.WORKSPACE}/ai_env/bin/activate"
            python "${env.WORKSPACE}/python/ai_code_analysis.py" \
                --path "${projectDir}" \
                --verbose
            deactivate
        """,
        returnStatus: true
    )
    
    echo "AI code analysis completed with status: ${result}"
    return [
        status: result
    ]
}

def processAnalysisOutput(String consoleOutput) {
    echo "Processing AI analysis results from console output..."
    
    // Parse the console output to extract critical and major issues
    def criticalIssuesMatch = (consoleOutput =~ /Critical issues: (\d+)/)
    def majorIssuesMatch = (consoleOutput =~ /Major issues: (\d+)/)
    
    def criticalIssues = 0
    def majorIssues = 0
    
    if (criticalIssuesMatch.find()) {
        criticalIssues = criticalIssuesMatch[0][1].toInteger()
    }
    
    if (majorIssuesMatch.find()) {
        majorIssues = majorIssuesMatch[0][1].toInteger()
    }
    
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

return this