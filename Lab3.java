import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;

public class Lab3 {

    static class MemInfo {
        long vmsize; //МиБ
        long vmrss;  //МиБ
        long minflt; //
    
    }

    public static void main(String[] args) throws IOException {
        //Опыт 1
        System.out.println("Опыт №1. Выделить - не значит получить.");

        int size = 1024 * 1024 * 1024;   // 1 ГиБ
        int pageSize = 4096;            // Размер страницы
        System.out.println("Размер страницы: " + pageSize + " байт");

        MemInfo startInfo = getMemInfo();
        printStage("Начало", startInfo, null);

        byte[] mem = new byte[size];
        MemInfo afterAlloc = getMemInfo();
        printStage("После выделения", afterAlloc, startInfo);

        long startTime = System.nanoTime();
        long checksum = 0; 
        for (int i = 0; i < size; i += pageSize) {
            checksum += mem[i];
        }
        
        long timeRead = (System.nanoTime() - startTime) / 1000000;
        MemInfo afterRead = getMemInfo();
        printStage("После первого прочтения", afterRead, afterAlloc);
        System.out.println("  -> Время чтения: " + timeRead + " мс, Контрольная сумма: " + checksum);

        // Первая запись
        startTime = System.nanoTime();
        for (int i = 0; i < size; i += pageSize) {
            mem[i] = 1;
        }

        long timeWrite1 = (System.nanoTime() - startTime) / 1000000;
        MemInfo afterWrite1 = getMemInfo();
        printStage("После первой записи", afterWrite1, afterRead);
        System.out.println("  -> Время первой записи: " + timeWrite1 + " мс");

        // Вторая запись
        startTime = System.nanoTime();
        for (int i = 0; i < size; i += pageSize) {
            mem[i] = 2;
        }    

        long timeWrite2 = (System.nanoTime() - startTime) / 1000000;
        MemInfo afterWrite2 = getMemInfo();
        printStage("После второй записи", afterWrite2, afterWrite1);
        System.out.println("  -> Время второй записи: " + timeWrite2 + " мс"); 

        //
        System.out.println("  -> Проверка: mem[0]=" + mem[0] + ", mem[" + pageSize + "]=" + mem[pageSize]);

        mem = null;
        System.gc();
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {}
        MemInfo afterFree = getMemInfo();
        printStage("После освобождения", afterFree, afterWrite2);

        System.out.println("\n Опыт №2. Матрица по строкам и по столбцам");
        int N = 8192;
        System.out.println("Создание массива " + N + "x" + N + " (32-бит int)");
        int[] a = new int[N * N];
        Random random = new Random(42);
        for (int i = 0; i < a.length; i++) {
            a[i] = random.nextInt(100);
        }

        long sumRows = 0;
        long[] timesRows = new long[3];
        for (int run = 0; run < 3; run++) {
            startTime = System.nanoTime();
            long currentSum = 0;
            for (int i = 0; i < N; i++){
                for (int j = 0; j < N; j++) {
                    currentSum += a[i* N + j];
                }
            }
            timesRows[run] = (System.nanoTime() - startTime) / 1000000;
            sumRows = currentSum;

        }

        double avgRows = (timesRows[0] + timesRows[1] + timesRows[2]) / 3.0;

        long sumCols = 0;
        long[] timesCols = new long[3];
        for (int run = 0; run < 3; run++) {
            startTime = System.nanoTime();
            long currentSum = 0;
            for (int j = 0; j < N; j++) {
                for (int i = 0; i < N; i++) {
                    currentSum += a[i * N + j];
                }
            }
            timesCols[run] = (System.nanoTime() - startTime) / 1000000;
            sumCols = currentSum;

        }

        double avgCols = (timesCols[0] + timesCols[1] + timesCols[2]) / 3.0;

        System.out.println("Сумма по строкам: " + sumRows + ", среднее время: " + String.format("%.2f", avgRows) + " мс");
        System.out.println("Сумма по столбам: " + sumCols + ", среднее время: " + String.format("%.2f", avgCols) + " мс");
        System.out.println("Во сколько раз медленнее обход по столбам: " + String.format("%.2f", avgCols / avgRows) + "x");
    }

    private static MemInfo getMemInfo() throws IOException {
        MemInfo info = new MemInfo();

        String status = new String(Files.readAllBytes(Paths.get("/proc/self/status")));
        for (String line : status.split("\n")) {
            if (line.startsWith("VmSize:")) {
                info.vmsize = Long.parseLong(line.split("\\s+")[1]) / 1024; // из Киб в Миб
            } else if (line.startsWith("VmRSS")) {
                info.vmrss = Long.parseLong(line.split("\\s+")[1]) / 1024; // из Киб в Миб
            }
        }

        String stat = new String(Files.readAllBytes(Paths.get("/proc/self/stat")));
        int lastParen = stat.lastIndexOf(')');
        String[] parts = stat.substring(lastParen + 1).trim().split("\\s+");
        info.minflt = Long.parseLong(parts[7]);

        return info;
    }

    private static void printStage(String stageName, MemInfo current, MemInfo prev) {
        long deltaMinflt = (prev != null) ? (current.minflt - prev.minflt) : 0;
        System.out.printf("%-25s | VmSize: %6d МиБ | RSS: %6d Миб |Minor faults: %7d (Δ: %d)%n",
            stageName, current.vmsize, current.vmrss, current.minflt, deltaMinflt
        );
    }
}