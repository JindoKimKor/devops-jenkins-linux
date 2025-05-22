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
    
    // Initialize default values
    def criticalIssues = 0
    def majorIssues = 0
    def warningIssues = 0
    def minorIssues = 0
    def infoIssues = 0
    
    // Parse the console output to extract issue counts
    // Look for patterns like "Critical issues: 5"
    def criticalMatch = (consoleOutput =~ /Critical issues: (\d+)/)
    def majorMatch = (consoleOutput =~ /Major issues: (\d+)/)
    def warningMatch = (consoleOutput =~ /Warnings: (\d+)/)
    def minorMatch = (consoleOutput =~ /Minor issues: (\d+)/)
    def infoMatch = (consoleOutput =~ /Info: (\d+)/)
    
    if (criticalMatch.find()) {
        criticalIssues = criticalMatch[0][1].toInteger()
    }
    
    if (majorMatch.find()) {
        majorIssues = majorMatch[0][1].toInteger()
    }
    
    if (warningMatch.find()) {
        warningIssues = warningMatch[0][1].toInteger()
    }
    
    if (minorMatch.find()) {
        minorIssues = minorMatch[0][1].toInteger()
    }
    
    if (infoMatch.find()) {
        infoIssues = infoMatch[0][1].toInteger()
    }
    
    echo "Analysis Results:"
    echo "  Critical: ${criticalIssues}"
    echo "  Major: ${majorIssues}"
    echo "  Warnings: ${warningIssues}"
    echo "  Minor: ${minorIssues}"
    echo "  Info: ${infoIssues}"
    
    // Define quality gate thresholds
    def criticalThreshold = 0   // No critical issues allowed
    def majorThreshold = 5      // Max 5 major issues allowed
    def warningThreshold = 15   // Max 15 warnings allowed
    
    // Check if quality gate passes
    def passed = (criticalIssues <= criticalThreshold && 
                  majorIssues <= majorThreshold && 
                  warningIssues <= warningThreshold)
    
    // Calculate quality score
    def totalIssues = criticalIssues + majorIssues + warningIssues + minorIssues
    def qualityScore = Math.max(0, 100 - (criticalIssues * 20 + majorIssues * 10 + warningIssues * 5 + minorIssues * 1))
    
    echo "Quality gate ${passed ? 'PASSED' : 'FAILED'}"
    echo "Quality score: ${qualityScore}/100"
    
    return [
        passed: passed,
        criticalIssues: criticalIssues,
        majorIssues: majorIssues,
        warningIssues: warningIssues,
        minorIssues: minorIssues,
        infoIssues: infoIssues,
        criticalThreshold: criticalThreshold,
        majorThreshold: majorThreshold,
        warningThreshold: warningThreshold,
        totalIssues: totalIssues,
        qualityScore: qualityScore
    ]
}

def generateQualityReport(Map analysisResults) {
    echo "Generating quality report..."
    
    def report = """
    ====== AI CODE ANALYSIS QUALITY REPORT ======
    
    Quality Score: ${analysisResults.qualityScore}/100
    Status: ${analysisResults.passed ? 'PASSED' : 'FAILED'}
    
    Issue Breakdown:
    - Critical Issues: ${analysisResults.criticalIssues}/${analysisResults.criticalThreshold}
    - Major Issues: ${analysisResults.majorIssues}/${analysisResults.majorThreshold}  
    - Warning Issues: ${analysisResults.warningIssues}/${analysisResults.warningThreshold}
    - Minor Issues: ${analysisResults.minorIssues}
    - Info Issues: ${analysisResults.infoIssues}
    
    Total Issues Found: ${analysisResults.totalIssues}
    
    Quality Gate Thresholds:
    - Critical: ${analysisResults.criticalThreshold} (Zero tolerance)
    - Major: ${analysisResults.majorThreshold}
    - Warnings: ${analysisResults.warningThreshold}
    
    =============================================
    """
    
    echo report
    return report
}

def archiveAnalysisResults(String reportPath) {
    echo "Archiving analysis results..."
    
    if (fileExists(reportPath)) {
        archiveArtifacts artifacts: reportPath, allowEmptyArchive: false
        echo "Report archived: ${reportPath}"
        
        // Also try to publish as build artifact
        try {
            publishHTML([
                allowMissing: false,
                alwaysLinkToLastBuild: true,
                keepAll: true,
                reportDir: '.',
                reportFiles: reportPath,
                reportName: 'AI Code Analysis Report'
            ])
        } catch (Exception e) {
            echo "Could not publish HTML report: ${e.getMessage()}"
        }
        
        return true
    } else {
        echo "Report file not found: ${reportPath}"
        return false
    }
}

def cleanupOldReports(String workspace, Integer keepCount = 5) {
    echo "Cleaning up old AI analysis reports..."
    
    try {
        sh """
            cd "${workspace}"
            # Keep only the last ${keepCount} report files
            ls -t ai_report_*.json 2>/dev/null | tail -n +${keepCount + 1} | xargs rm -f || true
            echo "Cleanup completed"
        """
    } catch (Exception e) {
        echo "Error during cleanup: ${e.getMessage()}"
    }
}

// Utility method to check if analysis should run
def shouldRunAnalysis(String projectDir) {
    echo "Checking if AI analysis should run..."
    
    // Check if there are any code files to analyze
    def hasCodeFiles = sh(
        script: """
            find "${projectDir}" -type f \\( -name "*.py" -o -name "*.js" -o -name "*.java" -o -name "*.ts" -o -name "*.jsx" -o -name "*.tsx" \\) | head -1
        """,
        returnStdout: true
    ).trim()
    
    if (!hasCodeFiles) {
        echo "No code files found to analyze"
        return false
    }
    
    echo "Code files found, analysis will proceed"
    return true
}

// Method to validate analysis environment
def validateEnvironment() {
    echo "Validating AI analysis environment..."
    
    try {
        // Check Python version
        def pythonVersion = sh(
            script: "python --version",
            returnStdout: true
        ).trim()
        echo "Python version: ${pythonVersion}"
        
        // Check pip
        sh "python -m pip --version"
        echo "pip is available"
        
        return true
    } catch (Exception e) {
        echo "Environment validation failed: ${e.getMessage()}"
        return false
    }
}

// Method to handle analysis failures gracefully
def handleAnalysisFailure(Exception error, String stage = "unknown") {
    echo "Handling analysis failure in stage: ${stage}"
    echo "Error: ${error.getMessage()}"
    
    // Create a minimal failure report
    def failureReport = [
        passed: false,
        criticalIssues: 999,  // High number to ensure quality gate fails
        majorIssues: 999,
        warningIssues: 0,
        minorIssues: 0,
        infoIssues: 0,
        criticalThreshold: 0,
        majorThreshold: 5,
        warningThreshold: 15,
        totalIssues: 999,
        qualityScore: 0,
        error: error.getMessage(),
        stage: stage
    ]
    
    return failureReport
}

return this