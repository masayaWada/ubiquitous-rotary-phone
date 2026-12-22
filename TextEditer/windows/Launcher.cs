// ファイル 1 つの TextEditer.exe。中に入れてあるアプリを初回だけ展開して、起動する。
// Windows に最初から入っている .NET Framework で動く(C# 5 で書く)。
using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Threading;
using System.Windows.Forms;

[assembly: AssemblyTitle("てみぃエディター")]
[assembly: AssemblyProduct("TextEditer")]
[assembly: AssemblyVersion("@VERSION@.0")]
[assembly: AssemblyFileVersion("@VERSION@.0")]

static class Launcher
{
    // 版と中身のハッシュ。中身が変われば別のフォルダに展開する
    const string Id = "@ID@";

    [STAThread]
    static int Main()
    {
        Application.EnableVisualStyles();
        try
        {
            string apps = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "TextEditer", "app");
            string app = Path.Combine(apps, Id);
            // 続けて 2 回開かれても、展開は 1 つずつ行う
            using (var mutex = new Mutex(false, "Local\\TextEditer-setup"))
            {
                try { mutex.WaitOne(); } catch (AbandonedMutexException) { }
                try
                {
                    if (!File.Exists(Path.Combine(app, "ready.txt")) || !File.Exists(Path.Combine(app, "TextEditer.exe")))
                    {
                        ExtractWithWindow(app);
                    }
                    DeleteOthers(apps, app);
                }
                finally { mutex.ReleaseMutex(); }
            }

            var start = new ProcessStartInfo(Path.Combine(app, "TextEditer.exe"));
            start.UseShellExecute = false;
            start.WorkingDirectory = app;
            start.EnvironmentVariables["TEXTEDITER_CONFIG"] = ConfigFolder();
            using (Process.Start(start)) { }
            return 0;
        }
        catch (Exception e)
        {
            MessageBox.Show("起動できませんでした。\n\n" + e.Message, "てみぃエディター",
                MessageBoxButtons.OK, MessageBoxIcon.Error);
            return 1;
        }
    }

    /// exe の隣に config があればそれを、なければ「ドキュメント」の TextEditer を使う
    static string ConfigFolder()
    {
        string beside = Path.Combine(Path.GetDirectoryName(Assembly.GetExecutingAssembly().Location), "config");
        if (Directory.Exists(beside))
        {
            return beside;
        }
        string folder = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments), "TextEditer", "config");
        Directory.CreateDirectory(Path.GetDirectoryName(folder));
        return folder;
    }

    static void ExtractWithWindow(string app)
    {
        Exception error = null;
        using (var form = new Form())
        {
            form.Text = "てみぃエディター";
            form.ClientSize = new Size(380, 90);
            form.FormBorderStyle = FormBorderStyle.FixedDialog;
            form.ControlBox = false;
            form.StartPosition = FormStartPosition.CenterScreen;
            form.Controls.Add(new Label {
                Text = "初めて開くための準備をしています…", AutoSize = true, Location = new Point(18, 18) });
            form.Controls.Add(new ProgressBar {
                Style = ProgressBarStyle.Marquee, Location = new Point(20, 48), Size = new Size(340, 18) });
            form.Shown += delegate
            {
                var thread = new Thread(delegate()
                {
                    try { Extract(app); } catch (Exception e) { error = e; }
                    form.BeginInvoke(new Action(form.Close));
                });
                thread.IsBackground = true;
                thread.Start();
            };
            Application.Run(form);
        }
        if (error != null)
        {
            throw new IOException(error.Message, error);
        }
    }

    /// 途中で止まったものを使わないよう、別名に展開し終えてから名前を変える
    static void Extract(string app)
    {
        string working = app + ".working";
        if (Directory.Exists(working)) { Directory.Delete(working, true); }
        if (Directory.Exists(app)) { Directory.Delete(app, true); }
        Directory.CreateDirectory(working);
        using (var stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("app.zip"))
        using (var zip = new ZipArchive(stream, ZipArchiveMode.Read))
        {
            zip.ExtractToDirectory(working);
        }
        File.WriteAllText(Path.Combine(working, "ready.txt"), Id);
        // ウイルス対策ソフトが調べている間は、名前を変えられないことがある
        for (int i = 0; ; i++)
        {
            try { Directory.Move(working, app); return; }
            catch (IOException) { if (i >= 20) { throw; } }
            catch (UnauthorizedAccessException) { if (i >= 20) { throw; } }
            Thread.Sleep(500);
        }
    }

    /// 前の版が展開したものを片付ける。使用中なら名前を変えられないので、そのまま残す
    static void DeleteOthers(string apps, string app)
    {
        foreach (string folder in Directory.GetDirectories(apps))
        {
            if (string.Equals(folder, app, StringComparison.OrdinalIgnoreCase)) { continue; }
            try
            {
                string old = folder.EndsWith(".old") ? folder : folder + ".old";
                if (old != folder) { Directory.Move(folder, old); }
                Directory.Delete(old, true);
            }
            catch (IOException) { }
            catch (UnauthorizedAccessException) { }
        }
    }
}
