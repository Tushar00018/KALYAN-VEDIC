import ServiceCard from '@components/card'
import { useGetServices } from 'src/queries/useGetServices'
import { useGetRecentViewed } from 'src/queries/useGetRecentViewed'
import { Service } from 'src/typing/responses'
import Loading from '@components/loading/Index'
import './dashboard.scss'
import { useSelector } from 'react-redux'
import { RootState } from 'src/store/store'
import { GrHomeRounded } from "react-icons/gr";
import { IoFastFoodOutline } from "react-icons/io5";
import { FiCamera } from "react-icons/fi";
import { SlMusicToneAlt } from "react-icons/sl";
import { SlStar } from "react-icons/sl";
import { useEffect } from 'react'
import { useBreadCrumb } from 'src/hooks/useBreadCrumb'

const Dashboard: React.FC = () => {
  const userId = useSelector((state: RootState) => state.commonDataReducer.metaData.id);
  const { data: allServices, isLoading } = useGetServices();
  const { data: recentViewedServices } = useGetRecentViewed(userId);
  const { updateCrumbs } = useBreadCrumb();

  useEffect(() => {
    updateCrumbs({key: 'dashboard', title: 'Dashboard', path: '/dashboard', state: {}})
  }, []);

  if (isLoading) {
    return <Loading isForCards />
  }

  const categories = [
    {
      key: 'hall',
      title: 'Halls',
    },
    {
      key: 'catering',
      title: 'Catering',
    },
    {
      key: 'photography',
      title: 'Photography',
    },
    {
      key: 'musicDj',
      title: 'Music & DJ',
    },
    {
      key: 'decor',
      title: 'Decor',
    }
  ]

  const iconsMap: Record<typeof categories[number]['key'], any> = {
    decor: SlStar,
    hall: GrHomeRounded,
    photography: FiCamera,
    musicDj: SlMusicToneAlt,
    catering: IoFastFoodOutline,
  }

  return (
    <div className="dashboard">
      <div className="categories-section">
        <h3 className="section-title">Browse by Category</h3>
        <div className="categories-grid">
          {categories.map((categorie, idx) => {
            const Icon = iconsMap[categorie.key];
            return (
              <div key={idx} className="category-card">
                <div className="icon-wrapper"><Icon size={26} /></div>
                <span>{categorie.title}</span>
              </div>
            );
          })}
        </div>
      </div>
      {(recentViewedServices as Service[])?.length > 0 && (
        <section className="recent-services">
          <h3 className="section-title">Recently Viewed</h3>
          <div className="dashboard-cards horizontal-scroll">
            {(recentViewedServices as Service[])?.map((service) => (
              <ServiceCard key={service.id} service={service} isMiniCard />
            ))}
          </div>
        </section>
      )}
      <section className="all-services">
        <h3 className="section-title">All Services</h3>
        <div className="dashboard-cards grid-view">
          {(allServices as Service[])?.map((service) => (
            <ServiceCard key={service.id} service={service} />
          ))}
        </div>
      </section>
    </div>
  )
}

export default Dashboard;