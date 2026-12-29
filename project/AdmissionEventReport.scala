import java.io.{BufferedOutputStream, DataOutputStream}
import java.nio.file.{Files, Path, Paths, StandardOpenOption}
import sbt._
import sbt.testing.TestSelector

/** Reports the tests observed by sbt using CNCF's admission event protocol. */
object AdmissionEventReport {
  private val _output = sys.props.get("cncf.sbt.admission.events").map(Paths.get(_))

  final class Collector extends TestReportListener {
    private var _active = false
    private var _events = Vector.empty[(String, String, String)]
    private var _invalid = false

    def begin(): Unit = synchronized {
      require(!_active, "An admission test run is already active")
      _active = true
    }

    def reset(): Unit = synchronized {
      _active = false
      _events = Vector.empty
      _invalid = false
    }

    def startGroup(name: String): Unit = ()

    def endGroup(name: String, failure: Throwable): Unit = synchronized {
      if (_active) _invalid = true
    }

    def endGroup(name: String, result: sbt.protocol.testing.TestResult): Unit = synchronized {
      if (_active && result != sbt.protocol.testing.TestResult.Passed) _invalid = true
    }

    def testEvent(event: TestEvent): Unit = synchronized {
      if (_active) event.detail.foreach { detail =>
        detail.selector() match {
          case test: TestSelector if _events.size < 4096 =>
            _events :+= ((detail.fullyQualifiedName(), test.testName(), detail.status().name()))
          case _ => _invalid = true
        }
      }
    }

    def complete(selected: Vector[(String, String)], log: Logger): Unit = synchronized {
      val observed = _events.map { case (suite, test, _) => suite -> test }
      require(_active && !_invalid && selected.nonEmpty && selected.distinct == selected &&
        observed.distinct == observed && observed.toSet == selected.toSet &&
        _events.forall(_._3 == "Success"), "Admission test evidence does not match the selected successful cases")
      _output match {
        case Some(path) => _write_report(path, selected)
        case None => log.info(s"BoK admission checks passed (${observed.size} tests)")
      }
    }

    private def _write_report(path: Path, selected: Vector[(String, String)]): Unit = {
      val stream = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(path, StandardOpenOption.CREATE_NEW)))
      try {
        stream.writeUTF("cncf.sbt.admission.events.v2")
        stream.writeUTF(path.getFileName.toString)
        stream.writeInt(selected.size)
        selected.foreach { case (suite, test) =>
          stream.writeUTF(suite)
          stream.writeUTF(test)
        }
        stream.writeInt(_events.size)
        _events.foreach { case (suite, test, status) =>
          stream.writeUTF(suite)
          stream.writeUTF(test)
          stream.writeUTF(status)
        }
        stream.writeBoolean(true)
      } finally stream.close()
    }
  }
}
