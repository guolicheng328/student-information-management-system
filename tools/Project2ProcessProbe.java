import com.sims.dao.DaoFactory;
import com.sims.service.Services;
import com.sims.model.Student;
import java.nio.file.Path;
public final class Project2ProcessProbe {
    public static void main(String[] args) {
        try (Services s=new Services(DaoFactory.derby(Path.of(args[0])))) {
            if(s.studentService().getAll().size()!=90 || s.classInfoService().getAll().size()!=9 || s.rewardPunishmentService().getAll().size()!=7
                    || s.enrollmentService().getAll().size()!=900 || s.gradeService().getAll().size()!=854) throw new AssertionError("Import count mismatch");
            Student student=s.studentService().findById("2024010101").orElseThrow();
            if(args[1].equals("update")) {
                s.studentService().updateStudent(student.getId(),"进程验证",student.getGender(),"苗族",student.getPoliticalStatus(),student.getBirthDate(),student.getMajor(),student.getClassName(),student.getCollege(),student.getPhone(),student.getEnrollYear(),student.getEnrollmentStatus());
            } else if(!student.getEthnicity().equals("苗族") || !student.getName().equals("进程验证")) throw new AssertionError("Restart persistence mismatch");
            System.out.println("PASS process "+args[1]+" six-table counts and extended fields");
        }
    }
}
