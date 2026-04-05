using System;
using System.Diagnostics;
using System.IO;

class Program
{
    static void Main(string[] args)
    {
        try
        {
            ProcessStartInfo psi = new ProcessStartInfo();
            psi.FileName = "java";
            psi.Arguments = "-cp \"build\\classes;src;lib\\sqlite-jdbc.jar;lib\\slf4j-api.jar;lib\\slf4j-simple.jar\" com.Aman.tilegame.GameEngine";
            psi.UseShellExecute = false;
            psi.CreateNoWindow = true;
            psi.WorkingDirectory = AppDomain.CurrentDomain.BaseDirectory;
            
            Process process = Process.Start(psi);
            process.WaitForExit();
        }
        catch (Exception)
        {
             // Fallback to bat file
             try {
                 ProcessStartInfo bat = new ProcessStartInfo("run_game.bat");
                 bat.WorkingDirectory = AppDomain.CurrentDomain.BaseDirectory;
                 Process.Start(bat);
             } catch {}
        }
    }
}
