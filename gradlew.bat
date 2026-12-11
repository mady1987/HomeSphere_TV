@rem
@rem Copyright 2015 the original author or authors.
@rem
@rem Licensed under the Apache License, Version 2.0 (the "License");
@rem you may not use this file except in compliance with the License.
@rem You may obtain a copy of the License at
@rem
@rem      https://www.apache.org/licenses/LICENSE-2.0
@rem
@rem Unless required by applicable law or agreed to in writing, software
@rem distributed under the License is distributed on an "AS IS" BASIS,
@rem WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
@rem See the License for the specific language governing permissions and
@rem limitations under the License.
@rem

@if "%DEBUG%"=="" @echo off
@rem ##########################################################################
@rem
@rem  Gradle startup script for Windows
@rem
@rem ##########################################################################

@rem Set local scope for the variables with windows NT shell
if "%OS%"=="Windows_NT" setlocal

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

@rem Resolve any "." and ".." in APP_HOME to make it shorter.
for %%i in ("%APP_HOME%") do set APP_HOME=%%~fi

@rem Use a valid JAVA_HOME, then the repository JDK, then java.exe on PATH.
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" goto useJavaHome
set "JAVA_HOME=%APP_HOME%jdk-17\jdk-17.0.21.1+2"
if exist "%JAVA_HOME%\bin\java.exe" goto useJavaHome
where java.exe >nul 2>&1
if not errorlevel 1 (
    set "JAVA_EXE=java.exe"
    goto execute
)
echo. 1>&2
echo ERROR: Java 17 was not found. Set JAVA_HOME to a JDK 17 installation. 1>&2
goto fail
:useJavaHome
set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
:execute
@rem Setup the command line
set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar
@rem Execute Gradle with JAVA_HOME environment variable (no java.home system property)
"%JAVA_EXE%" %DEFAULT_JVM_OPTS% %JAVA_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*

:end
@rem End local scope for the variables with windows NT shell
if %ERRORLEVEL% equ 0 goto mainEnd
:fail
rem Set variable GRADLE_EXIT_CONSOLE if you need the _script_ return code instead of
set EXIT_CODE=%ERRORLEVEL%
if %EXIT_CODE% neq 0 set EXIT_CODE=1
if not ""=="GRADLE_EXIT_CONSOLE" exit %EXIT_CODE%
exit /b %EXIT_CODE%
:mainEnd
if "%OS%"=="Windows_NT" endlocal

:omega
